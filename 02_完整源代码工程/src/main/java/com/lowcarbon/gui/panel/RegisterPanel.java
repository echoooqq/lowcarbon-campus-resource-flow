package com.lowcarbon.gui.panel;

import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.gui.MainFrame;
import com.lowcarbon.service.UserService;
import com.lowcarbon.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 注册面板。
 * <p>
 * 提供新用户注册表单（用户名 + 密码 + 确认密码），注册成功后引导返回登录界面。
 * 注册请求通过 {@link SwingWorker} 异步执行，避免阻塞事件派发线程。
 *
 * @author lowcarbon-team
 * @since 2026-11-09
 */
public class RegisterPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(RegisterPanel.class.getName());

    private final MainFrame mainFrame;
    private final UserService userService;

    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JPasswordField confirmField;
    private final JButton registerButton;

    /**
     * 构造注册面板。
     *
     * @param mainFrame 主窗口引用（用于导航回登录界面）
     */
    public RegisterPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        this.userService = new UserService();

        JPanel form = com.lowcarbon.gui.ui.AuthLayout.build(this, "加入低碳校园", "创建账号，从第一件闲置开始");
        usernameField = new JTextField(18);
        passwordField = new JPasswordField(18);
        confirmField = new JPasswordField(18);
        usernameField.setToolTipText("3–20 位，字母开头，可含字母、数字和下划线");
        passwordField.setToolTipText("6–32 位密码");
        com.lowcarbon.gui.ui.AuthLayout.field(form, 2, "用户名 · 字母开头，3–20 位", usernameField);
        com.lowcarbon.gui.ui.AuthLayout.field(form, 3, "密码 · 6–32 位", passwordField);
        com.lowcarbon.gui.ui.AuthLayout.field(form, 4, "再次输入密码", confirmField);
        registerButton = com.lowcarbon.gui.ui.CampusTheme.primary(new JButton("创建我的账号  →"));
        com.lowcarbon.gui.ui.AuthLayout.add(form, 5, registerButton);
        JButton backButton = new JButton("已有账号？  返回登录");
        com.lowcarbon.gui.ui.AuthLayout.add(form, 6, backButton);

        // 事件绑定
        registerButton.addActionListener(e -> doRegister());
        backButton.addActionListener(e -> mainFrame.showLogin());
        confirmField.addActionListener(e -> doRegister());
    }

    /**
     * 执行注册：先在事件层做格式预校验（快速反馈），再异步调用 Service 层完成注册。
     */
    private void doRegister() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        // 事件层预校验，业务层会再次完整校验（防御性编程）
        String err = Validator.validateUsername(username);
        if (err == null) {
            err = Validator.validatePassword(password);
        }
        if (err == null) {
            err = Validator.validatePasswordConfirm(password, confirm);
        }
        if (err != null) {
            JOptionPane.showMessageDialog(this, err, "输入错误", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!registerButton.isEnabled()) return;
        registerButton.setEnabled(false);
        registerButton.setText("正在创建账号…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                userService.register(username, password, confirm);
                return null;
            }

            @Override
            protected void done() {
                registerButton.setEnabled(true);
                registerButton.setText("创建我的账号  →");
                try {
                    get();
                    clearFields();
                    JOptionPane.showMessageDialog(RegisterPanel.this,
                            "注册成功，请使用新账号登录", "注册成功", JOptionPane.INFORMATION_MESSAGE);
                    mainFrame.showLogin();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    if (cause instanceof BusinessException) {
                        JOptionPane.showMessageDialog(RegisterPanel.this, cause.getMessage(),
                                "注册失败", JOptionPane.WARNING_MESSAGE);
                    } else {
                        LOGGER.log(Level.SEVERE, "注册过程发生未知异常", e);
                        JOptionPane.showMessageDialog(RegisterPanel.this, "系统异常，请稍后再试",
                                "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }

    /**
     * 清空表单输入。
     */
    private void clearFields() {
        usernameField.setText("");
        passwordField.setText("");
        confirmField.setText("");
    }
}
