package com.teach.teach.utils;

import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.bytedeco.javacv.Java2DFrameConverter;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

/**
 * 视频帧提取工具，从视频URL中提取第一帧作为封面
 */
@Slf4j
@Component
public class VideoFrameExtractor {

    /**
     * 从视频URL提取第一帧画面，返回JPEG字节数组
     *
     * @param videoUrl 视频的远程URL
     * @return JPEG图片字节数组，失败返回null
     */
    public byte[] extractFirstFrame(String videoUrl) {
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(videoUrl)) {
            grabber.start();

            // 尝试跳到第1秒，避免全黑帧
            long totalMicros = grabber.getLengthInTime();
            if (totalMicros > 1_000_000) {
                grabber.setTimestamp(1_000_000); // 1秒位置
            }

            Frame frame = grabber.grabImage();
            if (frame == null) {
                log.warn("无法从视频中抓取帧: {}", videoUrl);
                return null;
            }

            try (Java2DFrameConverter converter = new Java2DFrameConverter()) {
                BufferedImage image = converter.convert(frame);
                if (image == null) {
                    log.warn("帧转换为图片失败: {}", videoUrl);
                    return null;
                }

                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ImageIO.write(image, "jpg", baos);
                log.info("视频帧提取成功, 大小: {} bytes", baos.size());
                return baos.toByteArray();
            }
        } catch (Exception e) {
            log.error("视频帧提取失败: {}", videoUrl, e);
            return null;
        }
    }
}
