package com.example.logistics.controller.system;

import com.example.logistics.common.ApiResponse;
import com.example.logistics.common.ErrorCode;
import com.example.logistics.domain.entity.Permission;
import com.example.logistics.domain.entity.Role;
import com.example.logistics.domain.entity.RolePermission;
import com.example.logistics.domain.entity.User;
import com.example.logistics.domain.entity.UserRole;
import com.example.logistics.dto.system.PermissionUpsertRequest;
import com.example.logistics.dto.system.RolePermissionAssignRequest;
import com.example.logistics.dto.system.RoleRow;
import com.example.logistics.dto.system.RoleUpsertRequest;
import com.example.logistics.dto.system.UserRoleAssignRequest;
import com.example.logistics.dto.system.UserRow;
import com.example.logistics.dto.system.UserUpsertRequest;
import com.example.logistics.exception.BusinessException;
import com.example.logistics.infra.mapper.RolePermissionMapper;
import com.example.logistics.infra.mapper.UserRoleMapper;
import com.example.logistics.service.PermissionService;
import com.example.logistics.service.RoleService;
import com.example.logistics.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/system")
@PreAuthorize("hasAuthority('SYSTEM_MANAGE')")
public class SystemController {
    private final UserService userService;
    private final RoleService roleService;
    private final PermissionService permissionService;
    private final UserRoleMapper userRoleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PasswordEncoder passwordEncoder;

    private static final Set<String> BUILT_IN_ROLE_CODES = Set.of(
            "ROLE_CS",
            "ROLE_SCHEDULE",
            "ROLE_STATION",
            "ROLE_WAREHOUSE",
            "ROLE_DELIVERY",
            "ROLE_FINANCE",
            "ROLE_ADMIN"
    );

    private static final Set<String> BUILT_IN_PERMISSION_CODES = Set.of(
            "CUSTOMER_MANAGE",
            "ORDER_MANAGE",
            "SCHEDULE_MANAGE",
            "STATION_MANAGE",
            "WAREHOUSE_MANAGE",
            "FINANCE_MANAGE",
            "SYSTEM_MANAGE"
    );

    public SystemController(UserService userService, RoleService roleService, PermissionService permissionService, UserRoleMapper userRoleMapper, RolePermissionMapper rolePermissionMapper, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.roleService = roleService;
        this.permissionService = permissionService;
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/users")
    public ApiResponse<List<UserRow>> listUsers(@RequestParam(value = "username", required = false) String username,
                                                @RequestParam(value = "realName", required = false) String realName) {
        List<User> users = userService.lambdaQuery()
                .like(username != null && !username.isBlank(), User::getUsername, username)
                .like(realName != null && !realName.isBlank(), User::getRealName, realName)
                .orderByDesc(User::getId)
                .list();
        if (users.isEmpty()) {
            return ApiResponse.ok(List.of());
        }
        List<Long> userIds = users.stream().map(User::getId).filter(Objects::nonNull).toList();
        Map<Long, List<Long>> roleIdsByUserId = userRoleMapper.selectList(null).stream()
                .filter(ur -> ur.getUserId() != null && userIds.contains(ur.getUserId()))
                .collect(Collectors.groupingBy(UserRole::getUserId, Collectors.mapping(UserRole::getRoleId, Collectors.toList())));

        List<UserRow> rows = users.stream()
                .map(u -> new UserRow(u.getId(), u.getUsername(), u.getRealName(), u.getEnabled(), roleIdsByUserId.getOrDefault(u.getId(), List.of())))
                .collect(Collectors.toList());
        return ApiResponse.ok(rows);
    }

    @PostMapping("/users")
    public ApiResponse<UserRow> createUser(@RequestBody UserUpsertRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String username = request.getUsername().trim();
        boolean exists = userService.lambdaQuery().eq(User::getUsername, username).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setRealName(request.getRealName());
        user.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        String password = request.getPassword() == null || request.getPassword().isBlank() ? "123456" : request.getPassword();
        user.setPassword(passwordEncoder.encode(password));
        userService.save(user);
        return ApiResponse.ok(new UserRow(user.getId(), user.getUsername(), user.getRealName(), user.getEnabled(), List.of()));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<UserRow> updateUser(@PathVariable Long id, @RequestBody UserUpsertRequest request) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (request != null) {
            if (request.getUsername() != null && !request.getUsername().isBlank()) {
                String username = request.getUsername().trim();
                boolean exists = userService.lambdaQuery().eq(User::getUsername, username).ne(User::getId, id).exists();
                if (exists) {
                    throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "用户名已存在");
                }
                user.setUsername(username);
            }
            if (request.getRealName() != null) {
                user.setRealName(request.getRealName());
            }
            if (request.getEnabled() != null) {
                user.setEnabled(request.getEnabled());
            }
            if (request.getPassword() != null && !request.getPassword().isBlank()) {
                user.setPassword(passwordEncoder.encode(request.getPassword()));
            }
        }
        userService.updateById(user);
        List<Long> roleIds = userRoleMapper.selectList(null).stream()
                .filter(ur -> id.equals(ur.getUserId()))
                .map(UserRole::getRoleId)
                .collect(Collectors.toList());
        return ApiResponse.ok(new UserRow(user.getId(), user.getUsername(), user.getRealName(), user.getEnabled(), roleIds));
    }

    @DeleteMapping("/users/{id}")
    public ApiResponse<Void> deleteUser(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if ("admin".equalsIgnoreCase(user.getUsername())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "admin 用户不可删除");
        }
        userRoleMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, id));
        userService.removeById(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/users/{id}/roles")
    public ApiResponse<List<Long>> getUserRoles(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        List<Long> roleIds = userRoleMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, id))
                .stream()
                .map(UserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return ApiResponse.ok(roleIds);
    }

    @PutMapping("/users/{id}/roles")
    public ApiResponse<Void> setUserRoles(@PathVariable Long id, @RequestBody UserRoleAssignRequest request) {
        User user = userService.getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        List<Long> roleIds = request == null || request.getRoleIds() == null ? List.of() : request.getRoleIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!roleIds.isEmpty()) {
            long exists = roleService.lambdaQuery().in(Role::getId, roleIds).count();
            if (exists != roleIds.size()) {
                throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "部分角色不存在");
            }
        }
        userRoleMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRole>().eq(UserRole::getUserId, id));
        if (!roleIds.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            List<UserRole> urs = new ArrayList<>();
            for (Long rid : roleIds) {
                UserRole ur = new UserRole();
                ur.setUserId(id);
                ur.setRoleId(rid);
                ur.setCreatedAt(now);
                ur.setUpdatedAt(now);
                urs.add(ur);
            }
            for (UserRole ur : urs) {
                userRoleMapper.insert(ur);
            }
        }
        return ApiResponse.ok(null);
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleRow>> listRoles(@RequestParam(value = "name", required = false) String name,
                                                @RequestParam(value = "code", required = false) String code) {
        List<Role> roles = roleService.lambdaQuery()
                .like(name != null && !name.isBlank(), Role::getName, name)
                .like(code != null && !code.isBlank(), Role::getCode, code)
                .orderByDesc(Role::getId)
                .list();
        return ApiResponse.ok(roles.stream()
                .map(r -> new RoleRow(r.getId(), r.getName(), r.getCode(), BUILT_IN_ROLE_CODES.contains(r.getCode())))
                .collect(Collectors.toList()));
    }

    @PostMapping("/roles")
    public ApiResponse<RoleRow> createRole(@RequestBody RoleUpsertRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank() || request.getCode() == null || request.getCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String code = request.getCode().trim();
        if (BUILT_IN_ROLE_CODES.contains(code)) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "角色编码与系统初始化角色冲突");
        }
        boolean exists = roleService.lambdaQuery().eq(Role::getCode, code).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "角色编码已存在");
        }
        Role role = new Role();
        role.setName(request.getName().trim());
        role.setCode(code);
        roleService.save(role);
        return ApiResponse.ok(new RoleRow(role.getId(), role.getName(), role.getCode(), false));
    }

    @PutMapping("/roles/{id}")
    public ApiResponse<RoleRow> updateRole(@PathVariable Long id, @RequestBody RoleUpsertRequest request) {
        Role role = roleService.getById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (BUILT_IN_ROLE_CODES.contains(role.getCode())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "系统初始化角色不可修改");
        }
        if (request == null || request.getName() == null || request.getName().isBlank() || request.getCode() == null || request.getCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String code = request.getCode().trim();
        if (BUILT_IN_ROLE_CODES.contains(code)) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "角色编码与系统初始化角色冲突");
        }
        boolean exists = roleService.lambdaQuery().eq(Role::getCode, code).ne(Role::getId, id).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "角色编码已存在");
        }
        role.setName(request.getName().trim());
        role.setCode(code);
        roleService.updateById(role);
        return ApiResponse.ok(new RoleRow(role.getId(), role.getName(), role.getCode(), false));
    }

    @DeleteMapping("/roles/{id}")
    public ApiResponse<Void> deleteRole(@PathVariable Long id) {
        Role role = roleService.getById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (BUILT_IN_ROLE_CODES.contains(role.getCode())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "系统初始化角色不可删除");
        }
        long used = userRoleMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserRole>().eq(UserRole::getRoleId, id));
        if (used > 0) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "角色已被用户使用，不能删除");
        }
        rolePermissionMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, id));
        roleService.removeById(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/roles/{id}/permissions")
    public ApiResponse<List<Long>> getRolePermissions(@PathVariable Long id) {
        Role role = roleService.getById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        List<Long> permissionIds = rolePermissionMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, id))
                .stream()
                .map(RolePermission::getPermissionId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return ApiResponse.ok(permissionIds);
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<Void> setRolePermissions(@PathVariable Long id, @RequestBody RolePermissionAssignRequest request) {
        Role role = roleService.getById(id);
        if (role == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (BUILT_IN_ROLE_CODES.contains(role.getCode())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "系统初始化角色不可配置权限");
        }
        List<Long> permissionIds = request == null || request.getPermissionIds() == null ? List.of() : request.getPermissionIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!permissionIds.isEmpty()) {
            long exists = permissionService.lambdaQuery().in(Permission::getId, permissionIds).count();
            if (exists != permissionIds.size()) {
                throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "部分权限不存在");
            }
        }
        rolePermissionMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RolePermission>().eq(RolePermission::getRoleId, id));
        if (!permissionIds.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            List<RolePermission> rps = new ArrayList<>();
            for (Long pid : permissionIds) {
                RolePermission rp = new RolePermission();
                rp.setRoleId(id);
                rp.setPermissionId(pid);
                rp.setCreatedAt(now);
                rp.setUpdatedAt(now);
                rps.add(rp);
            }
            for (RolePermission rp : rps) {
                rolePermissionMapper.insert(rp);
            }
        }
        return ApiResponse.ok(null);
    }

    @GetMapping("/permissions")
    public ApiResponse<List<Permission>> listPermissions() {
        return ApiResponse.ok(permissionService.lambdaQuery().orderByDesc(Permission::getId).list());
    }

    @PostMapping("/permissions")
    public ApiResponse<Permission> createPermission(@RequestBody PermissionUpsertRequest request) {
        if (request == null || request.getName() == null || request.getName().isBlank() || request.getCode() == null || request.getCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String code = request.getCode().trim();
        boolean exists = permissionService.lambdaQuery().eq(Permission::getCode, code).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "权限编码已存在");
        }
        Permission permission = new Permission();
        permission.setName(request.getName().trim());
        permission.setCode(code);
        permission.setType(request.getType());
        permissionService.save(permission);
        return ApiResponse.ok(permission);
    }

    @PutMapping("/permissions/{id}")
    public ApiResponse<Permission> updatePermission(@PathVariable Long id, @RequestBody PermissionUpsertRequest request) {
        Permission permission = permissionService.getById(id);
        if (permission == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (BUILT_IN_PERMISSION_CODES.contains(permission.getCode())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "系统初始化权限不可修改");
        }
        if (request == null || request.getName() == null || request.getName().isBlank() || request.getCode() == null || request.getCode().isBlank()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }
        String code = request.getCode().trim();
        if (BUILT_IN_PERMISSION_CODES.contains(code)) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "权限编码与系统初始化权限冲突");
        }
        boolean exists = permissionService.lambdaQuery().eq(Permission::getCode, code).ne(Permission::getId, id).exists();
        if (exists) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "权限编码已存在");
        }
        permission.setName(request.getName().trim());
        permission.setCode(code);
        permission.setType(request.getType());
        permissionService.updateById(permission);
        return ApiResponse.ok(permission);
    }

    @DeleteMapping("/permissions/{id}")
    public ApiResponse<Void> deletePermission(@PathVariable Long id) {
        Permission permission = permissionService.getById(id);
        if (permission == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        if (BUILT_IN_PERMISSION_CODES.contains(permission.getCode())) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "系统初始化权限不可删除");
        }
        long used = rolePermissionMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<RolePermission>().eq(RolePermission::getPermissionId, id));
        if (used > 0) {
            throw new BusinessException(ErrorCode.STATE_ERROR.getCode(), "权限已被角色使用，不能删除");
        }
        permissionService.removeById(id);
        return ApiResponse.ok(null);
    }
}
