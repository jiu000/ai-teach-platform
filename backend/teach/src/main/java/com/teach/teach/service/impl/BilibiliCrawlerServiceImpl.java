package com.teach.teach.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.teach.teach.common.RC;
import com.teach.teach.dto.BilibiliDTO.*;
import com.teach.teach.dto.CourseDTO.EpisodeAddDTO;
import com.teach.teach.entity.Course;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.BilibiliCrawlerService;
import com.teach.teach.service.CourseService;
import com.teach.teach.utils.CosUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class BilibiliCrawlerServiceImpl implements BilibiliCrawlerService {

    private static final String LOG_PREFIX = "[BilibiliCrawler] ";
    private static final String TASK_KEY_PREFIX = "crawl:task:";
    private static final String PYTHON_CMD = "python";

    private final CosUtil cosUtil;
    private final CourseService courseService;
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    private final ApplicationContext applicationContext;

    // 记录已取消的任务
    private static final Set<String> cancelledTasks = ConcurrentHashMap.newKeySet();

    @Override
    public BilibiliListResponse listVideos(String url) {
        try {
            String scriptPath = resolveScriptPath();
            log.info("{} 获取视频列表, URL: {}, 脚本: {}", LOG_PREFIX, url, scriptPath);

            ProcessBuilder pb = new ProcessBuilder(
                    PYTHON_CMD, scriptPath,
                    "--action", "list",
                    "--url", url
            );
            pb.redirectErrorStream(true);
            pb.environment().put("PYTHONIOENCODING", "utf-8");

            Process process = pb.start();

            String output = readStream(process.getInputStream());
            boolean exited = process.waitFor(5, TimeUnit.MINUTES);
            if (!exited) {
                process.destroyForcibly();
                log.warn("{} Python 进程超时，已强制终止", LOG_PREFIX);
            }
            int exitCode = process.exitValue();
            log.info("{} Python 进程退出码: {}", LOG_PREFIX, exitCode);

            String stdout = extractLastJsonLine(output);

            if (stdout == null || stdout.isBlank()) {
                BilibiliListResponse resp = new BilibiliListResponse();
                resp.setSuccess(false);
                resp.setTotal(0);
                resp.setVideos(Collections.emptyList());
                resp.setError("Python 脚本无 JSON 输出，原始输出: " + (output != null ? output.substring(0, Math.min(output.length(), 300)) : ""));
                return resp;
            }

            return objectMapper.readValue(stdout.trim(), BilibiliListResponse.class);

        } catch (Exception e) {
            log.error("{} 获取视频列表失败", LOG_PREFIX, e);
            BilibiliListResponse resp = new BilibiliListResponse();
            resp.setSuccess(false);
            resp.setTotal(0);
            resp.setVideos(Collections.emptyList());
            resp.setError(e.getMessage());
            return resp;
        }
    }

    @Override
    public String batchImport(Long courseId, String url, List<Integer> videoIndexes,
                              List<String> videoTitles, Long operatorId) {
        Course course = courseService.getById(courseId);
        if (course == null) {
            throw new BusinessException(RC.COURSE_NOT_FOUND);
        }

        String taskId = UUID.randomUUID().toString().replace("-", "").substring(0, 16);

        CrawlTaskProgress progress = new CrawlTaskProgress();
        progress.setTaskId(taskId);
        progress.setTotal(videoIndexes.size());
        progress.setCompleted(0);
        progress.setFailed(0);
        progress.setCurrentTitle("准备中...");
        progress.setStatus("RUNNING");
        saveProgress(taskId, progress);

        // 通过 ApplicationContext 获取代理对象，确保 @Async 生效（解决同类内部调用问题）
        BilibiliCrawlerService proxy = applicationContext.getBean(BilibiliCrawlerService.class);
        proxy.asyncImport(taskId, courseId, url, videoIndexes, videoTitles, operatorId);

        return taskId;
    }

    @Override
    public CrawlTaskProgress getProgress(String taskId) {
        Object obj = redisTemplate.opsForValue().get(TASK_KEY_PREFIX + taskId);
        if (obj == null) {
            CrawlTaskProgress p = new CrawlTaskProgress();
            p.setTaskId(taskId);
            p.setStatus("NOT_FOUND");
            return p;
        }
        return objectMapper.convertValue(obj, CrawlTaskProgress.class);
    }

    @Override
    public void cancelTask(String taskId) {
        cancelledTasks.add(taskId);
        CrawlTaskProgress progress = getProgress(taskId);
        if ("RUNNING".equals(progress.getStatus())) {
            progress.setStatus("CANCELLED");
            progress.setCurrentTitle("已取消");
            saveProgress(taskId, progress);
        }
        log.info("{} 任务已标记为取消: {}", LOG_PREFIX, taskId);
    }

    @Async
    public void asyncImport(String taskId, Long courseId, String url,
                            List<Integer> videoIndexes, List<String> videoTitles,
                            Long operatorId) {
        CrawlTaskProgress progress = getProgress(taskId);
        String scriptPath = resolveScriptPath();
        Path tempDir = null;

        try {
            tempDir = Files.createTempDirectory("bilibili_crawl_");
            log.info("{} 开始批量导入, taskId: {}", LOG_PREFIX, taskId);

            // 获取当前已有集数，从最大集号+1开始编号
            var existingEpisodes = courseService.getEpisodes(courseId);
            int startEpisodeNumber = 1;
            if (existingEpisodes != null && !existingEpisodes.isEmpty()) {
                startEpisodeNumber = existingEpisodes.stream()
                        .mapToInt(e -> e.getEpisodeNumber())
                        .max().orElse(0) + 1;
            }

            for (int i = 0; i < videoIndexes.size(); i++) {
                // 检查是否已取消
                if (cancelledTasks.remove(taskId)) {
                    log.info("{} 任务被用户取消: {}", LOG_PREFIX, taskId);
                    progress.setStatus("CANCELLED");
                    progress.setCurrentTitle("已取消");
                    saveProgress(taskId, progress);
                    return;
                }

                int videoIndex = videoIndexes.get(i);
                String title = (videoTitles != null && i < videoTitles.size())
                        ? videoTitles.get(i) : "第" + videoIndex + "集";

                progress.setCurrentTitle("下载中: " + title);
                saveProgress(taskId, progress);

                try {
                    // 1. 用 Python 脚本下载视频到临时文件
                    String outputPath = tempDir.resolve(videoIndex + ".mp4").toString();
                    log.info("{} 下载视频 {}/{}: {}", LOG_PREFIX, i + 1, videoIndexes.size(), title);

                    ProcessBuilder pb = new ProcessBuilder(
                            PYTHON_CMD, scriptPath,
                            "--action", "download",
                            "--url", url,
                            "--index", String.valueOf(videoIndex),
                            "--output", outputPath
                    );
                    pb.redirectErrorStream(true);
                    pb.environment().put("PYTHONIOENCODING", "utf-8");

                    Process process = pb.start();
                    String rawOutput = readStream(process.getInputStream());
                    boolean finished = process.waitFor(10, TimeUnit.MINUTES);
                    if (!finished) {
                        process.destroyForcibly();
                        log.warn("{} 下载超时: {}", LOG_PREFIX, title);
                        progress.setFailed(progress.getFailed() + 1);
                        saveProgress(taskId, progress);
                        continue;
                    }

                    // 解析下载结果
                    String stdout = extractLastJsonLine(rawOutput);
                    if (stdout == null) {
                        log.warn("{} 下载无输出: {}", LOG_PREFIX, title);
                        progress.setFailed(progress.getFailed() + 1);
                        saveProgress(taskId, progress);
                        continue;
                    }

                    @SuppressWarnings("unchecked")
                    Map<String, Object> downloadResult = objectMapper.readValue(stdout.trim(), Map.class);
                    Boolean downloadSuccess = (Boolean) downloadResult.get("success");
                    String filePath = (String) downloadResult.get("filePath");

                    if (!Boolean.TRUE.equals(downloadSuccess) || filePath == null || filePath.isBlank()) {
                        log.warn("{} 视频下载失败: {}, 错误: {}", LOG_PREFIX, title, downloadResult.get("error"));
                        progress.setFailed(progress.getFailed() + 1);
                        saveProgress(taskId, progress);
                        continue;
                    }

                    // 2. 读取临时文件并上传到 COS（不保留在服务器）
                    progress.setCurrentTitle("上传中: " + title);
                    saveProgress(taskId, progress);

                    File videoFile = new File(filePath);
                    if (!videoFile.exists()) {
                        log.warn("{} 下载文件不存在: {}", LOG_PREFIX, filePath);
                        progress.setFailed(progress.getFailed() + 1);
                        saveProgress(taskId, progress);
                        continue;
                    }

                    byte[] fileBytes = Files.readAllBytes(videoFile.toPath());
                    String cosUrl = cosUtil.uploadBytes(fileBytes, "video/bilibili/", "mp4");
                    log.info("{} 上传COS成功: {}", LOG_PREFIX, cosUrl);

                    // 立即删除临时文件，不占用磁盘
                    videoFile.delete();

                    // 3. 创建课程集数
                    int episodeNumber = startEpisodeNumber + i;

                    EpisodeAddDTO dto = new EpisodeAddDTO(
                            title,          // title
                            cosUrl,         // videoUrl（COS 地址）
                            null,           // coverUrl
                            null,           // description
                            null,           // duration
                            episodeNumber,  // episodeNumber
                            title,          // episodeTitle
                            false           // isFree
                    );
                    courseService.addEpisode(courseId, dto, operatorId);
                    log.info("{} 集数创建成功: {} -> 第{}集", LOG_PREFIX, title, episodeNumber);

                    progress.setCompleted(progress.getCompleted() + 1);
                    saveProgress(taskId, progress);

                } catch (Exception e) {
                    log.error("{} 处理视频失败: {}", LOG_PREFIX, title, e);
                    progress.setFailed(progress.getFailed() + 1);
                    saveProgress(taskId, progress);
                }
            }

            progress.setStatus("COMPLETED");
            progress.setCurrentTitle("全部完成");
            saveProgress(taskId, progress);
            log.info("{} 批量导入完成, taskId: {}, 成功: {}, 失败: {}",
                    LOG_PREFIX, taskId, progress.getCompleted(), progress.getFailed());

        } catch (Exception e) {
            log.error("{} 批量导入异常, taskId: {}", LOG_PREFIX, taskId, e);
            progress.setStatus("FAILED");
            progress.setErrorMessage(e.getMessage());
            saveProgress(taskId, progress);
        } finally {
            // 清理临时目录
            if (tempDir != null) {
                try {
                    Files.walk(tempDir)
                            .sorted(Comparator.reverseOrder())
                            .map(Path::toFile)
                            .forEach(File::delete);
                } catch (IOException ignored) {}
            }
        }
    }

    private void saveProgress(String taskId, CrawlTaskProgress progress) {
        redisTemplate.opsForValue().set(TASK_KEY_PREFIX + taskId, progress, 1, TimeUnit.HOURS);
    }

    private String resolveScriptPath() {
        String[] candidates = {
                System.getProperty("user.dir") + "/../爬虫/bilibili_api.py",
                System.getProperty("user.dir") + "/../../爬虫/bilibili_api.py",
                "d:/ai_teach/爬虫/bilibili_api.py",
        };
        for (String path : candidates) {
            File f = new File(path);
            if (f.exists()) {
                return f.getAbsolutePath();
            }
        }
        return "d:/ai_teach/爬虫/bilibili_api.py";
    }

    private String readStream(InputStream is) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        }
    }

    private String extractLastJsonLine(String output) {
        if (output == null || output.isBlank()) return null;
        String[] lines = output.split("\n");
        for (int i = lines.length - 1; i >= 0; i--) {
            String line = lines[i].trim();
            if (line.startsWith("{") && line.endsWith("}")) {
                return line;
            }
        }
        return null;
    }
}
