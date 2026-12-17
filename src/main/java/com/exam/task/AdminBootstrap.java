package com.exam.task;

import com.exam.common.Role;
import com.exam.config.AppProperties;
import com.exam.entity.SysUser;
import com.exam.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 管理员账号初始化：启动时若不存在 ADMIN 账号则自动创建。
 * <p>
 * 用户名固定为 {@code admin}，初始密码取 {@link AppProperties#getAdminInitPassword()}，
 * 使用 BCrypt 加密存储。root 容器与 DispatcherServlet 子容器都会发布 ContextRefreshedEvent，
 * 这里用原子标记保证只执行一次。
 */
@Component
public class AdminBootstrap implements ApplicationListener<ContextRefreshedEvent> {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    /** 管理员登录名 */
    private static final String ADMIN_USERNAME = "admin";
    /** 管理员姓名 */
    private static final String ADMIN_REAL_NAME = "系统管理员";

    private final SysUserMapper sysUserMapper;
    private final AppProperties appProperties;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final AtomicBoolean executed = new AtomicBoolean(false);

    @Autowired
    public AdminBootstrap(SysUserMapper sysUserMapper, AppProperties appProperties) {
        this.sysUserMapper = sysUserMapper;
        this.appProperties = appProperties;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        if (!executed.compareAndSet(false, true)) {
            return;
        }
        try {
            if (sysUserMapper.countByRole(Role.ADMIN) > 0) {
                log.info("管理员账号已存在，跳过初始化");
                return;
            }
            String initPassword = appProperties.getAdminInitPassword();
            if (initPassword == null || initPassword.isBlank()) {
                log.error("未配置 admin.init.password，管理员账号未创建");
                return;
            }

            SysUser admin = new SysUser();
            admin.setUsername(ADMIN_USERNAME);
            admin.setRealName(ADMIN_REAL_NAME);
            admin.setPasswordHash(passwordEncoder.encode(initPassword));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(1);
            admin.setFailCount(0);
            sysUserMapper.insert(admin);
            log.info("已初始化管理员账号 username={} userId={}，请登录后立即修改初始密码",
                    ADMIN_USERNAME, admin.getId());
        } catch (Exception e) {
            // 数据库不可用时不应阻断应用启动
            log.error("初始化管理员账号失败，请检查数据库连接与 sys_user 表", e);
        }
    }
}
