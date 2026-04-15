# RBAC 权限系统实现方案

> 基于项目现有架构（Spring Boot 3.2 + MyBatis-Plus + Spring Security + Redis）的完整 RBAC 实现

---

## 一、现状分析

### 当前权限机制

项目目前使用 `UserType` 枚举实现简单的角色控制：

```
STUDENT(1) < TEACHER(2) < ADMIN(3) < SUPER_ADMIN(4)
```

**存在的问题：**
- `SecurityUser.getAuthorities()` 只返回单个 `ROLE_` 权限，无法细粒度控制
- `SecurityConfig` 中权限规则硬编码（如 `/api/admin/**` 只允许 ADMIN/SUPER_ADMIN）
- `PermissionCheckUtil` 仅做层级比较，无法支持自定义角色（如"助教"）
- 数据库中 `role`、`permission`、`user_role`、`role_permission` 四张表已建好但未使用

### 目标

将现有的枚举权限升级为**数据库驱动的动态 RBAC**，同时保持对现有 `UserType` 的兼容。

---

## 二、数据库设计（已存在，无需修改）

```
user ──── user_role ──── role ──── role_permission ──── permission
```

### 表结构说明

| 表名 | 说明 | 关键字段 |
|------|------|---------|
| `user` | 用户表（已有） | `user_type`（保留兼容） |
| `role` | 角色表 | `role_code`（如 `ROLE_TEACHER`）、`is_system` |
| `permission` | 权限表 | `perm_code`（如 `article:create`）、`resource_type`（MENU/API/BUTTON）、`parent_id` |
| `user_role` | 用户-角色关联 | `user_id`、`role_id`、`assigned_by` |
| `role_permission` | 角色-权限关联 | `role_id`、`permission_id` |

### 权限码规范

格式：`{模块}:{操作}` 或 `{模块}:{子资源}:{操作}`

```
# 用户模块
user:list          用户列表
user:create        创建用户
user:update        修改用户
user:delete        删除用户
user:disable       禁用用户

# 文章模块
article:list       文章列表
article:create     发布文章
article:update     编辑文章
article:delete     删除文章
article:audit      审核文章

# 视频模块
video:list         视频列表
video:upload       上传视频
video:update       编辑视频
video:delete       删除视频
video:audit        审核视频

# 课程模块
course:list        课程列表
course:create      创建课程
course:update      编辑课程
course:delete      删除课程
course:publish     发布课程
course:episode:manage  管理集数

# 作业模块（扩展）
assignment:create  创建作业
assignment:grade   批改作业

# 系统管理
system:role:manage    角色管理
system:perm:manage    权限管理
system:log:view       查看日志
```

### 初始化数据 SQL

```sql
-- 系统内置角色
INSERT INTO `role` (`role_code`, `role_name`, `description`, `is_system`) VALUES
('ROLE_SUPER_ADMIN', '超级管理员', '拥有所有权限', 1),
('ROLE_ADMIN',       '管理员',     '平台管理权限', 1),
('ROLE_TEACHER',     '教师',       '课程和内容管理权限', 1),
('ROLE_STUDENT',     '学生',       '学习相关权限', 1),
('ROLE_ASSISTANT',   '助教',       '协助教师管理课程', 0);  -- 自定义角色示例

-- 权限定义（以文章模块为例）
INSERT INTO `permission` (`perm_code`, `perm_name`, `module`, `resource_type`, `resource_url`, `sort_order`) VALUES
('article:list',   '查看文章列表', 'article', 'API', '/api/articles',        1),
('article:create', '发布文章',     'article', 'API', '/api/articles',        2),
('article:update', '编辑文章',     'article', 'API', '/api/articles/{id}',   3),
('article:delete', '删除文章',     'article', 'API', '/api/articles/{id}',   4),
('article:audit',  '审核文章',     'article', 'API', '/api/articles/audit',  5);

-- 角色-权限绑定（TEACHER 拥有文章的增删改权限）
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id FROM `role` r, `permission` p
WHERE r.role_code = 'ROLE_TEACHER'
  AND p.perm_code IN ('article:list', 'article:create', 'article:update', 'article:delete');
```

---

## 三、后端实现

### 3.1 Mapper 层

**RoleMapper.java**
```java
@Mapper
public interface RoleMapper extends BaseMapper<Role> {

    // 查询用户的所有角色（含权限）
    @Select("""
        SELECT r.* FROM role r
        INNER JOIN user_role ur ON r.id = ur.role_id
        WHERE ur.user_id = #{userId}
          AND ur.deleted_at IS NULL
          AND r.deleted_at IS NULL
        """)
    List<Role> selectRolesByUserId(@Param("userId") Long userId);
}
```

**PermissionMapper.java**
```java
@Mapper
public interface PermissionMapper extends BaseMapper<Permission> {

    // 查询用户的所有权限码（通过角色关联）
    @Select("""
        SELECT DISTINCT p.perm_code FROM permission p
        INNER JOIN role_permission rp ON p.id = rp.permission_id
        INNER JOIN user_role ur ON rp.role_id = ur.role_id
        WHERE ur.user_id = #{userId}
          AND ur.deleted_at IS NULL
          AND rp.deleted_at IS NULL
          AND p.deleted_at IS NULL
        """)
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);

    // 查询角色的权限树（含父子层级）
    @Select("""
        SELECT p.* FROM permission p
        INNER JOIN role_permission rp ON p.id = rp.permission_id
        WHERE rp.role_id = #{roleId}
          AND rp.deleted_at IS NULL
          AND p.deleted_at IS NULL
        ORDER BY p.sort_order
        """)
    List<Permission> selectPermsByRoleId(@Param("roleId") Long roleId);
}
```

**UserRoleMapper.java**
```java
@Mapper
public interface UserRoleMapper extends BaseMapper<UserRole> {
}
```

### 3.2 Service 层

**RbacService.java（核心服务）**
```java
@Service
@RequiredArgsConstructor
@Slf4j
public class RbacService {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final UserRoleMapper userRoleMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CACHE_USER_PERMS = "rbac:user:perms:";
    private static final long CACHE_TTL_SECONDS = 1800; // 30分钟

    /**
     * 获取用户所有权限码（带 Redis 缓存）
     */
    public Set<String> getUserPermCodes(Long userId) {
        String cacheKey = CACHE_USER_PERMS + userId;

        // 1. 读缓存
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return new HashSet<>((List<String>) cached);
        }

        // 2. 查数据库
        List<String> permCodes = permissionMapper.selectPermCodesByUserId(userId);

        // 3. 写缓存
        redisTemplate.opsForValue().set(cacheKey, permCodes, CACHE_TTL_SECONDS, TimeUnit.SECONDS);

        return new HashSet<>(permCodes);
    }

    /**
     * 给用户分配角色
     */
    @Transactional
    public void assignRole(Long userId, Long roleId, Long operatorId) {
        // 检查是否已分配
        Long count = userRoleMapper.selectCount(
            new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId)
                .isNull(UserRole::getDeletedAt)
        );
        if (count > 0) return;

        UserRole userRole = new UserRole();
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        userRole.setAssignedBy(operatorId);
        userRoleMapper.insert(userRole);

        // 清除用户权限缓存
        evictUserPermCache(userId);
    }

    /**
     * 撤销用户角色
     */
    @Transactional
    public void revokeRole(Long userId, Long roleId) {
        userRoleMapper.delete(
            new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId)
        );
        evictUserPermCache(userId);
    }

    /**
     * 清除用户权限缓存（角色变更、权限变更时调用）
     */
    public void evictUserPermCache(Long userId) {
        redisTemplate.delete(CACHE_USER_PERMS + userId);
    }

    /**
     * 检查用户是否拥有指定权限
     */
    public boolean hasPermission(Long userId, String permCode) {
        return getUserPermCodes(userId).contains(permCode);
    }
}
```

### 3.3 改造 SecurityUser

将 `SecurityUser` 从只返回单个角色，改为同时携带所有权限码：

```java
@Data
public class SecurityUser implements UserDetails {
    private final User user;
    private final Set<String> permCodes; // 新增：权限码集合

    public SecurityUser(User user, Set<String> permCodes) {
        this.user = user;
        this.permCodes = permCodes != null ? permCodes : Collections.emptySet();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();

        // 1. 保留原有 UserType 角色（兼容现有 @PreAuthorize("hasRole('ADMIN')")）
        authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getUserType().name()));

        // 2. 新增细粒度权限码（供 @PreAuthorize("hasAuthority('article:create')") 使用）
        permCodes.forEach(code -> authorities.add(new SimpleGrantedAuthority(code)));

        return authorities;
    }

    // ... 其余方法不变
}
```

### 3.4 改造 UserDetailsService

```java
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;
    private final RbacService rbacService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
                .isNull(User::getDeletedAt)
        );
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }

        // 加载用户权限码
        Set<String> permCodes = rbacService.getUserPermCodes(user.getId());

        return new SecurityUser(user, permCodes);
    }
}
```

### 3.5 自定义权限注解（可选，更简洁）

```java
// 定义注解
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasAuthority('{value}')")
public @interface RequirePermission {
    String value();
}

// 使用示例
@PostMapping
@RequirePermission("article:create")
public R<Void> createArticle(@RequestBody ArticleDTO dto) { ... }
```

### 3.6 Controller 层使用示例

```java
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    // 方式1：使用 Spring Security 原生注解
    @GetMapping
    @PreAuthorize("hasAuthority('article:list')")
    public R<Page<ArticleVO>> listArticles(...) { ... }

    // 方式2：使用自定义注解（更简洁）
    @PostMapping
    @RequirePermission("article:create")
    public R<Void> createArticle(@RequestBody ArticleDTO dto) { ... }

    // 方式3：兼容旧的角色检查（无需修改）
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('article:delete')")
    public R<Void> deleteArticle(@PathVariable Long id) { ... }
}
```

### 3.7 角色管理 Controller

```java
@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class RoleController {

    private final RoleMapper roleMapper;
    private final PermissionMapper permissionMapper;
    private final RbacService rbacService;

    // 获取所有角色
    @GetMapping
    public R<List<Role>> listRoles() {
        return R.ok(roleMapper.selectList(null));
    }

    // 创建角色
    @PostMapping
    public R<Void> createRole(@RequestBody Role role) {
        role.setIsSystem(false); // 用户创建的角色不是系统角色
        roleMapper.insert(role);
        return R.ok();
    }

    // 给角色分配权限
    @PutMapping("/{roleId}/permissions")
    public R<Void> assignPermissions(
            @PathVariable Long roleId,
            @RequestBody List<Long> permissionIds) {
        // 先删除旧的权限关联
        rolePermissionMapper.delete(
            new LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, roleId)
        );
        // 批量插入新的权限关联
        permissionIds.forEach(permId -> {
            RolePermission rp = new RolePermission();
            rp.setRoleId(roleId);
            rp.setPermissionId(permId);
            rolePermissionMapper.insert(rp);
        });
        // 清除该角色下所有用户的权限缓存（需要遍历或广播）
        return R.ok();
    }

    // 给用户分配角色
    @PostMapping("/assign")
    public R<Void> assignRoleToUser(
            @RequestBody AssignRoleRequest request,
            @AuthenticationPrincipal SecurityUser currentUser) {
        rbacService.assignRole(request.getUserId(), request.getRoleId(), currentUser.getUser().getId());
        return R.ok();
    }
}
```

---

## 四、前端实现

### 4.1 权限数据存储（Pinia）

```typescript
// stores/permission.ts
import { defineStore } from 'pinia'
import { permissionApi } from '@/api/permission'

export const usePermissionStore = defineStore('permission', {
  state: () => ({
    permCodes: [] as string[],   // 用户权限码列表
    menuTree: [] as MenuItem[],  // 动态菜单树
  }),

  getters: {
    // 检查是否有某个权限
    hasPermission: (state) => (code: string) => state.permCodes.includes(code),
  },

  actions: {
    async loadPermissions() {
      const res = await permissionApi.getMyPermissions()
      this.permCodes = res.data.permCodes
      this.menuTree = res.data.menuTree
    },

    clearPermissions() {
      this.permCodes = []
      this.menuTree = []
    }
  }
})
```

### 4.2 权限指令（v-permission）

```typescript
// directives/permission.ts
import type { Directive } from 'vue'
import { usePermissionStore } from '@/stores/permission'

export const vPermission: Directive = {
  mounted(el, binding) {
    const permStore = usePermissionStore()
    const requiredPerm = binding.value as string

    if (!permStore.hasPermission(requiredPerm)) {
      // 无权限则隐藏元素
      el.parentNode?.removeChild(el)
    }
  }
}

// main.ts 注册
app.directive('permission', vPermission)
```

### 4.3 权限指令使用示例

```vue
<template>
  <!-- 有 article:create 权限才显示发布按钮 -->
  <el-button v-permission="'article:create'" type="primary" @click="handleCreate">
    发布文章
  </el-button>

  <!-- 有 article:delete 权限才显示删除按钮 -->
  <el-button v-permission="'article:delete'" type="danger" @click="handleDelete">
    删除
  </el-button>
</template>
```

### 4.4 动态路由（根据权限生成菜单）

```typescript
// router/dynamicRoutes.ts
import { usePermissionStore } from '@/stores/permission'

export function generateRoutes() {
  const permStore = usePermissionStore()

  const routes = []

  // 根据权限动态添加路由
  if (permStore.hasPermission('system:role:manage')) {
    routes.push({
      path: '/admin/roles',
      component: () => import('@/views/admin/RoleManagement.vue'),
      meta: { title: '角色管理', icon: 'Shield' }
    })
  }

  if (permStore.hasPermission('system:perm:manage')) {
    routes.push({
      path: '/admin/permissions',
      component: () => import('@/views/admin/PermissionManagement.vue'),
      meta: { title: '权限管理', icon: 'Key' }
    })
  }

  return routes
}
```

### 4.5 角色管理页面（核心逻辑）

```vue
<!-- views/admin/RoleManagement.vue -->
<template>
  <div>
    <!-- 角色列表 -->
    <el-table :data="roles">
      <el-table-column prop="roleName" label="角色名称" />
      <el-table-column prop="roleCode" label="角色代码" />
      <el-table-column label="操作">
        <template #default="{ row }">
          <el-button @click="openPermDialog(row)" :disabled="row.isSystem">
            配置权限
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 权限配置弹窗 -->
    <el-dialog v-model="permDialogVisible" title="配置权限">
      <el-tree
        ref="permTreeRef"
        :data="permTree"
        show-checkbox
        node-key="id"
        :default-checked-keys="checkedPermIds"
        :props="{ label: 'permName', children: 'children' }"
      />
      <template #footer>
        <el-button type="primary" @click="savePermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
```

---

## 五、Redis 缓存策略

| 缓存 Key | 内容 | TTL | 失效时机 |
|---------|------|-----|---------|
| `rbac:user:perms:{userId}` | 用户权限码列表 `List<String>` | 30分钟 | 用户角色变更、角色权限变更 |
| `rbac:role:perms:{roleId}` | 角色权限列表 `List<Permission>` | 1小时 | 角色权限变更 |
| `rbac:menu:{userId}` | 用户菜单树 | 30分钟 | 同上 |

**缓存失效级联逻辑：**

```
修改角色权限
  → 清除 rbac:role:perms:{roleId}
  → 查询该角色下所有用户
  → 批量清除 rbac:user:perms:{userId}

给用户分配/撤销角色
  → 清除 rbac:user:perms:{userId}
  → 清除 rbac:menu:{userId}
```

---

## 六、迁移策略（兼容现有代码）

### 阶段一：数据初始化（不改代码）

1. 执行初始化 SQL，为四个内置角色插入权限数据
2. 根据 `user.user_type` 批量同步 `user_role` 表：

```sql
-- 将现有用户的 user_type 同步到 user_role 表
INSERT INTO user_role (user_id, role_id, assigned_by)
SELECT u.id, r.id, 1
FROM user u
JOIN role r ON r.role_code = CONCAT('ROLE_', u.user_type)
WHERE u.deleted_at IS NULL
  AND r.deleted_at IS NULL
ON DUPLICATE KEY UPDATE updated_at = NOW();
```

### 阶段二：改造 SecurityUser（低风险）

- 改造 `SecurityUser` 和 `UserDetailsServiceImpl`，加载权限码
- 现有 `@PreAuthorize("hasRole('ADMIN')")` 注解**无需修改**，继续生效

### 阶段三：逐步迁移 Controller

- 新增接口直接使用 `@PreAuthorize("hasAuthority('xxx:yyy')")`
- 旧接口按需迁移，不强制一次性改完

### 阶段四：前端权限指令

- 注册 `v-permission` 指令
- 登录后调用 `/api/user/permissions` 加载权限码
- 逐步替换硬编码的角色判断

---

## 七、新增 API 接口

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| `GET` | `/api/user/permissions` | 获取当前用户权限码和菜单 | 已登录 |
| `GET` | `/api/admin/roles` | 获取所有角色 | `system:role:manage` |
| `POST` | `/api/admin/roles` | 创建角色 | `system:role:manage` |
| `PUT` | `/api/admin/roles/{id}` | 更新角色 | `system:role:manage` |
| `DELETE` | `/api/admin/roles/{id}` | 删除角色（非系统角色） | `system:role:manage` |
| `PUT` | `/api/admin/roles/{id}/permissions` | 配置角色权限 | `system:perm:manage` |
| `POST` | `/api/admin/roles/assign` | 给用户分配角色 | `system:role:manage` |
| `DELETE` | `/api/admin/roles/revoke` | 撤销用户角色 | `system:role:manage` |
| `GET` | `/api/admin/permissions` | 获取权限树 | `system:perm:manage` |

---

## 八、注意事项

1. **系统角色保护**：`is_system = 1` 的角色不允许删除和修改权限，前端禁用操作按钮，后端校验拦截

2. **SUPER_ADMIN 豁免**：超级管理员跳过所有权限检查，在 `RbacService.hasPermission()` 中特判：
   ```java
   if (user.getUserType() == UserType.SUPER_ADMIN) return true;
   ```

3. **权限缓存一致性**：角色权限变更时，需要广播清除该角色下所有用户的缓存。可用 Redis Pub/Sub 或直接查询 `user_role` 表批量删除

4. **软删除一致性**：`role`、`permission`、`user_role`、`role_permission` 均使用软删除，查询时注意 `deleted_at IS NULL` 条件（MyBatis-Plus `@TableLogic` 自动处理单表查询，联表查询需手动加条件）

5. **`user_type` 字段保留**：不删除 `user.user_type`，作为用户身份的语义标识（如区分教师和学生的业务逻辑），RBAC 权限码用于细粒度功能控制
