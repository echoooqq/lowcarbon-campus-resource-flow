package com.lowcarbon.gui.panel;

import com.lowcarbon.entity.User;
import com.lowcarbon.exception.BusinessException;
import com.lowcarbon.gui.MainFrame;
import com.lowcarbon.service.UserService;
import com.lowcarbon.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 修改密码对话框。
 * <p>
 * 输入旧密码、新密码与确认新密码，调用 {@link UserService#changePassword} 完成校验与重新加盐哈希。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class ChangePasswordDialog extends JDialog {

    private static final Logger LOGGER = Logger.getLogger(ChangePasswordDialog.class.getName());

    private final MainFrame mainFrame;
    private final UserService userService;

    private final JPasswordField oldPasswordField;
    private final JPasswordField newPasswordField;
    private final JPasswordField confirmPasswordField;
    private final JButton submitButton;
    private final JButton cancelButton;

    /**
     * 构造修改密码对话框（模态）。
     *
     * @param parent    父窗口
     * @param mainFrame 主窗口引用（获取当前登录用户）
     */
    public ChangePasswordDialog(Frame parent, MainFrame mainFrame) {
        super(parent, "修改密码", true);
        this.mainFrame = mainFrame;
        this.userService = new UserService();

        setSize(400, 280);
        setMinimumSize(new Dimension(360, 260));
        setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(parent);

        JPanel root = new JPanel(new BorderLayout(8, 8));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
        setContentPane(root);

        JPanel formPanel = new JPanel();
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));

        oldPasswordField = addPasswordRow(formPanel, "旧密码：");
        newPasswordField = addPasswordRow(formPanel, "新密码（" + Validator.MIN_PASSWORD_LENGTH
                + "~" + Validator.MAX_PASSWORD_LENGTH + " 位）：");
        confirmPasswordField = addPasswordRow(formPanel, "确认新密码：");
        root.add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        cancelButton = new JButton("取消");
        submitButton = new JButton("确认修改");
        buttonPanel.add(cancelButton);
        buttonPanel.add(submitButton);
        root.add(buttonPanel, BorderLayout.SOUTH);

        cancelButton.addActionListener(e -> dispose());
        submitButton.addActionListener(e -> doSubmit());
    }

    private JPasswordField addPasswordRow(JPanel container, String labelText) {
        JLabel label = new JLabel(labelText);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        JPasswordField field = new JPasswordField();
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        container.add(label);
        container.add(field);
        container.add(Box.createVerticalStrut(8));
        return field;
    }

    private void doSubmit() {
        User currentUser = mainFrame.getCurrentUser();
        if (currentUser == null) {
            JOptionPane.showMessageDialog(this, "请先登录", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String oldPassword = new String(oldPasswordField.getPassword());
        String newPassword = new String(newPasswordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        if (Validator.isBlank(oldPassword)) {
            JOptionPane.showMessageDialog(this, "请输入旧密码",
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            oldPasswordField.requestFocus();
            return;
        }
        String err = Validator.validatePassword(newPassword);
        if (err != null) {
            JOptionPane.showMessageDialog(this, "新密码：" + err,
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            newPasswordField.requestFocus();
            return;
        }
        err = Validator.validatePasswordConfirm(newPassword, confirmPassword);
        if (err != null) {
            JOptionPane.showMessageDialog(this, err,
                    "输入错误", JOptionPane.WARNING_MESSAGE);
            confirmPasswordField.requestFocus();
            return;
        }

        final Long userId = currentUser.getUserId();
        submitButton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                userService.changePassword(userId, oldPassword, newPassword);
                return null;
            }

            @Override
            protected void done() {
                submitButton.setEnabled(true);
                try {
                    get();
                    JOptionPane.showMessageDialog(ChangePasswordDialog.this,
                            "密码修改成功，下次登录请使用新密码。",
                            "成功", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    if (cause instanceof BusinessException) {
                        JOptionPane.showMessageDialog(ChangePasswordDialog.this, cause.getMessage(),
                                "修改失败", JOptionPane.WARNING_MESSAGE);
                    } else {
                        LOGGER.log(Level.SEVERE, "修改密码发生未知异常", e);
                        JOptionPane.showMessageDialog(ChangePasswordDialog.this,
                                "系统异常，请稍后再试", "错误", JOptionPane.ERROR_MESSAGE);
                    }
                }
            }
        }.execute();
    }
}
