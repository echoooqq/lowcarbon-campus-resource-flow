package com.lowcarbon.gui;

import com.lowcarbon.gui.ui.CampusTheme;
import com.lowcarbon.gui.ui.CampusIcon;
import com.lowcarbon.gui.ui.RoundedPanel;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.User;
import com.lowcarbon.gui.panel.ChangePasswordDialog;
import com.lowcarbon.gui.panel.FavoritePanel;
import com.lowcarbon.gui.panel.ItemListPanel;
import com.lowcarbon.gui.panel.ItemManagePanel;
import com.lowcarbon.gui.panel.ItemPublishPanel;
import com.lowcarbon.gui.panel.LoginPanel;
import com.lowcarbon.gui.panel.RegisterPanel;
import com.lowcarbon.gui.panel.StatisticsPanel;
import com.lowcarbon.gui.panel.TransactionPanel;
import com.lowcarbon.gui.panel.AdminPanel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * 系统主窗口（单窗口 + CardLayout 面板切换）。
 * <p>
 * 职责：
 * <ul>
 *   <li>作为所有业务面板的容器，通过 {@link CardLayout} 管理面板切换</li>
 *   <li>持有当前登录用户 {@link #currentUser}，登录成功后切换到主界面外壳</li>
 *   <li>主界面外壳 = 顶栏（用户信息 + 退出登录）+ 侧边导航 + 内容区</li>
 *   <li>提供登出入口，登出后清空登录态并返回登录界面</li>
 * </ul>
 * <p>
 * 面板解耦约定：各 Panel 只持有 MainFrame 引用进行导航，面板之间不直接通信。
 *
 * @author lowcarbon-team
 * @since 2026-11-09
 */
public class MainFrame extends JFrame {

    /** 登录面板卡片名。 */
    public static final String CARD_LOGIN = "LOGIN";

    /** 注册面板卡片名。 */
    public static final String CARD_REGISTER = "REGISTER";

    /** 登录后主界面卡片名。 */
    public static final String CARD_HOME = "HOME";

    /** 内容区卡片名：物品浏览大厅。 */
    public static final String CONTENT_ITEM_LIST = "ITEM_LIST";

    /** 内容区卡片名：物品发布 / 编辑。 */
    public static final String CONTENT_ITEM_PUBLISH = "ITEM_PUBLISH";

    /** 内容区卡片名：我发布的物品管理。 */
    public static final String CONTENT_ITEM_MANAGE = "ITEM_MANAGE";

    /** 内容区卡片名：我的收藏。 */
    public static final String CONTENT_FAVORITES = "FAVORITES";

    /** 内容区卡片名：流转记录。 */
    public static final String CONTENT_TX = "TX";

    /** 内容区卡片名：统计报表。 */
    public static final String CONTENT_STATS = "STATS";

    /** 内容区卡片名：管理员后台。 */
    public static final String CONTENT_ADMIN = "ADMIN";

    private static final String WINDOW_TITLE = "低碳校园资源循环流转桌面系统 v1.1.0";
    private static final int WINDOW_WIDTH = 1280;
    private static final int WINDOW_HEIGHT = 820;

    private final CardLayout cardLayout;
    private final JPanel cardPanel;

    /** 主界面内容区布局（物品大厅 / 发布 / 管理等功能面板）。 */
    private CardLayout contentLayout;

    /** 主界面内容区面板。 */
    private JPanel contentPanel;

    /** 物品浏览面板。 */
    private ItemListPanel itemListPanel;

    /** 物品发布 / 编辑面板。 */
    private ItemPublishPanel itemPublishPanel;

    /** 我发布的物品管理面板。 */
    private ItemManagePanel itemManagePanel;

    /** 我的收藏面板。 */
    private FavoritePanel favoritePanel;

    /** 流转记录面板。 */
    private TransactionPanel txPanel;

    /** 统计报表面板。 */
    private StatisticsPanel statsPanel;

    /** 管理员后台面板（仅管理员角色构建）。 */
    private AdminPanel adminPanel;

    /** 当前登录用户；未登录时为 {@code null}。 */
    private User currentUser;
    private final java.util.Map<String, JButton> navigation = new java.util.LinkedHashMap<>();
    private final LoginPanel loginPanel;
    private JPanel homeShell;
    private JLabel breadcrumb;
    private JLabel userSummary;
    private JLabel creditLabel;
    private boolean refreshingCredit;


    /**
     * 构造主窗口：初始化窗口属性并注册登录 / 注册卡片。
     */
    public MainFrame() {
        super(WINDOW_TITLE);
        cardLayout = new CardLayout();
        cardPanel = new JPanel(cardLayout);

        // 注册登录 / 注册卡片（主界面外壳在登录成功后动态构建）
        loginPanel = new LoginPanel(this);
        cardPanel.add(loginPanel, CARD_LOGIN);
        cardPanel.add(new RegisterPanel(this), CARD_REGISTER);

        setContentPane(cardPanel);
        setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
        setMinimumSize(new Dimension(1100, 720));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        showLogin();
    }

    // ==================== 导航 ====================

    /**
     * 切换到登录界面。
     */
    public void showLogin() {
        cardLayout.show(cardPanel, CARD_LOGIN);
        loginPanel.resetForLogin();
    }

    /**
     * 切换到注册界面。
     */
    public void showRegister() {
        cardLayout.show(cardPanel, CARD_REGISTER);
    }

    /**
     * 登录成功回调：记录当前用户，构建主界面外壳并切换。
     *
     * @param user 登录成功的用户
     */
    public void onLoginSuccess(User user) {
        this.currentUser = user;
        // 主界面外壳携带用户信息，每次登录重建以保证数据新鲜
        if (homeShell != null) cardPanel.remove(homeShell);
        homeShell = buildMainShell(user);
        cardPanel.add(homeShell, CARD_HOME);
        cardLayout.show(cardPanel, CARD_HOME);
        // 默认展示物品大厅并加载最新数据
        showItemList();
    }

    /**
     * 登出：清空当前登录用户，返回登录界面。
     */
    public void logout() {
        this.currentUser = null;
        if (homeShell != null) {
            cardPanel.remove(homeShell);
            homeShell = null;
        }
        contentLayout = null;
        navigation.clear();
        showLogin();
    }

    /**
     * 获取当前登录用户。
     *
     * @return 当前登录用户；未登录返回 {@code null}
     */
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * 导航到物品浏览大厅，并刷新列表数据。
     */
    public void showItemList() {
        if (contentLayout == null || itemListPanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode(); // 离开发布面板时放弃编辑中的未保存状态
        showContent(CONTENT_ITEM_LIST);
        itemListPanel.refreshCategories();
        itemListPanel.refresh();
    }

    /**
     * 导航到物品发布表单（新建模式）。
     */
    public void showItemPublish() {
        if (contentLayout == null || itemPublishPanel == null) {
            return;
        }
        itemPublishPanel.startNewItem();
        itemPublishPanel.refreshCategories();
        showContent(CONTENT_ITEM_PUBLISH);
    }

    /**
     * 导航到物品发布面板并进入编辑模式（编辑已有物品）。
     *
     * @param item 待编辑物品
     */
    public void showItemPublishForEdit(Item item) {
        if (contentLayout == null || itemPublishPanel == null) {
            return;
        }
        showContent(CONTENT_ITEM_PUBLISH);
        itemPublishPanel.editItem(item);
    }

    /**
     * 导航到"我发布的物品"管理面板，并刷新列表。
     */
    public void showItemManage() {
        if (contentLayout == null || itemManagePanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode();
        showContent(CONTENT_ITEM_MANAGE);
        itemManagePanel.refresh();
    }

    /**
     * 导航到"我的收藏"面板，并刷新收藏列表。
     */
    public void showFavoritePanel() {
        if (contentLayout == null || favoritePanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode();
        showContent(CONTENT_FAVORITES);
        favoritePanel.refresh();
    }

    /**
     * 导航到流转记录面板，并刷新列表。
     */
    public void showTransactionPanel() {
        if (contentLayout == null || txPanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode();
        showContent(CONTENT_TX);
        txPanel.refresh();
    }

    /**
     * 导航到统计报表面板，并刷新数据。
     */
    public void showStatisticsPanel() {
        if (contentLayout == null || statsPanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode();
        showContent(CONTENT_STATS);
        statsPanel.refresh();
    }

    /**
     * 导航到管理员后台面板，并刷新数据。仅管理员角色可调用（UI 层已做角色隐藏，
     * AdminService 内部会再次校验）。
     */
    public void showAdminPanel() {
        if (contentLayout == null || adminPanel == null) {
            return;
        }
        itemPublishPanel.exitEditMode();
        showContent(CONTENT_ADMIN);
        adminPanel.refresh();
    }

    // ==================== 主界面外壳 ====================

    /**
     * 构建登录后的主界面外壳：顶栏 + 侧边导航 + 内容区（CardLayout）。
     * <p>
     * 内容区面板按任务逐步接入：T4-2 物品大厅，T4-3 发布 + 我的管理，T4-4 ~ T4-6 后续接入。
     *
     * @param user 当前登录用户
     * @return 主界面外壳面板
     */
    private JPanel buildMainShell(User user) {
        navigation.clear();
        JPanel root = new JPanel(new BorderLayout());
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setBackground(CampusTheme.SIDEBAR);
        navPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, CampusTheme.LINE),
                BorderFactory.createEmptyBorder(22, 16, 20, 16)));
        navPanel.setPreferredSize(new Dimension(190, 0));
        JPanel brand = new JPanel(new BorderLayout(10, 0));
        brand.setOpaque(false);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(158, 42));
        brand.setPreferredSize(new Dimension(158, 42));
        brand.setMinimumSize(new Dimension(158, 42));
        JLabel mark = new JLabel(new CampusIcon(CampusIcon.Kind.LEAF, 23, java.awt.Color.WHITE));
        mark.setOpaque(true);
        mark.setBackground(CampusTheme.GREEN);
        mark.setPreferredSize(new Dimension(36, 36));
        mark.setHorizontalAlignment(SwingConstants.CENTER);
        brand.add(mark, BorderLayout.WEST);
        JPanel brandText = new JPanel(new java.awt.GridLayout(2, 1));
        brandText.setOpaque(false);
        JLabel name = new JLabel("低碳校园");
        name.setForeground(CampusTheme.BRAND_DARK);
        name.setFont(CampusTheme.font(Font.BOLD, 18));
        JLabel caption = new JLabel("资源循环流转");
        caption.setForeground(CampusTheme.MUTED);
        caption.setFont(CampusTheme.font(Font.PLAIN, 11));
        brandText.add(name);
        brandText.add(caption);
        brand.add(brandText, BorderLayout.CENTER);
        navPanel.add(brand);
        navPanel.add(Box.createVerticalStrut(28));
        addNavigation(navPanel, CONTENT_ITEM_LIST, "物品大厅", CampusIcon.Kind.GRID, this::showItemList);
        addNavigation(navPanel, CONTENT_ITEM_PUBLISH, "发布物品", CampusIcon.Kind.PLUS, this::showItemPublish);
        addNavigation(navPanel, CONTENT_ITEM_MANAGE, "我的物品", CampusIcon.Kind.BOX, this::showItemManage);
        addNavigation(navPanel, CONTENT_FAVORITES, "我的收藏", CampusIcon.Kind.HEART, this::showFavoritePanel);
        addNavigation(navPanel, CONTENT_TX, "流转记录", CampusIcon.Kind.HISTORY, this::showTransactionPanel);
        addNavigation(navPanel, CONTENT_STATS, "统计报表", CampusIcon.Kind.CHART, this::showStatisticsPanel);
        if (user.isAdmin()) {
            navPanel.add(Box.createVerticalStrut(16));
            addNavigation(navPanel, CONTENT_ADMIN, "管理员后台", CampusIcon.Kind.SHIELD, this::showAdminPanel);
        }
        navPanel.add(Box.createVerticalGlue());
        RoundedPanel tip = new RoundedPanel(10);
        tip.setBackground(CampusTheme.PALE);
        tip.setOutline(CampusTheme.PALE);
        tip.setLayout(new BorderLayout(0, 8));
        tip.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tip.setMaximumSize(new Dimension(158, 68));
        tip.setPreferredSize(new Dimension(158, 68));
        tip.setMinimumSize(new Dimension(158, 68));
        tip.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tipHeading = new JLabel("环保小贴士", new CampusIcon(CampusIcon.Kind.LEAF, 14,
                CampusTheme.GREEN), SwingConstants.LEFT);
        tipHeading.setFont(CampusTheme.font(Font.BOLD, 11));
        tipHeading.setForeground(CampusTheme.GREEN);
        tip.add(tipHeading, BorderLayout.NORTH);
        JLabel tipText = new JLabel("让闲置继续发挥价值");
        tipText.setFont(CampusTheme.font(Font.BOLD, 12));
        tipText.setForeground(CampusTheme.BRAND_DARK);
        tip.add(tipText, BorderLayout.CENTER);
        navPanel.add(tip);
        root.add(navPanel, BorderLayout.WEST);

        JPanel workspace = new JPanel(new BorderLayout());
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(CampusTheme.SURFACE);
        topBar.setPreferredSize(new Dimension(0, 64));
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, CampusTheme.LINE),
                BorderFactory.createEmptyBorder(12, 28, 12, 24)));
        breadcrumb = new JLabel("物品大厅  ›  浏览闲置",
                new CampusIcon(CampusIcon.Kind.GRID, 16, CampusTheme.GREEN), SwingConstants.LEFT);
        breadcrumb.setIconTextGap(10);
        breadcrumb.setForeground(CampusTheme.MUTED);
        topBar.add(breadcrumb, BorderLayout.WEST);
        JPanel userPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        userPanel.setOpaque(false);
        RoundedPanel avatar = new RoundedPanel(34);
        avatar.setLayout(new BorderLayout());
        avatar.setPreferredSize(new Dimension(34, 34));
        avatar.setBackground(new java.awt.Color(0xDDEBE1));
        avatar.setOutline(new java.awt.Color(0xDDEBE1));
        JLabel initial = new JLabel(user.getUsername().substring(0, 1).toUpperCase(), SwingConstants.CENTER);
        initial.setFont(CampusTheme.font(Font.BOLD, 14));
        initial.setForeground(CampusTheme.GREEN);
        avatar.add(initial);
        userPanel.add(avatar);
        userSummary = new JLabel(user.getUsername());
        userSummary.setToolTipText(user.isAdmin() ? "系统管理员" : "校园用户");
        userSummary.setFont(CampusTheme.font(Font.BOLD, 13));
        userPanel.add(userSummary);
        creditLabel = new JLabel("信用分 " + user.getCreditScore(),
                new CampusIcon(CampusIcon.Kind.SHIELD, 14, CampusTheme.GREEN), SwingConstants.LEFT);
        creditLabel.setForeground(CampusTheme.GREEN);
        creditLabel.setFont(CampusTheme.font(Font.BOLD, 11));
        creditLabel.setOpaque(true);
        creditLabel.setBackground(CampusTheme.PALE);
        creditLabel.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));
        userPanel.add(creditLabel);
        javax.swing.JPopupMenu accountMenu = new javax.swing.JPopupMenu();
        javax.swing.JMenuItem password = new javax.swing.JMenuItem("修改密码");
        password.addActionListener(e -> new ChangePasswordDialog(this, this).setVisible(true));
        javax.swing.JMenuItem logout = new javax.swing.JMenuItem("退出登录");
        logout.addActionListener(e -> logout());
        accountMenu.add(password);
        accountMenu.addSeparator();
        accountMenu.add(logout);
        JButton accountButton = new JButton(new CampusIcon(CampusIcon.Kind.DOWN, 14, CampusTheme.MUTED));
        accountButton.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        accountButton.putClientProperty("campus.flat", true);
        accountButton.setToolTipText("账户菜单：修改密码、退出登录");
        accountButton.setName("account-menu");
        accountButton.addActionListener(e -> accountMenu.show(accountButton, 0, accountButton.getHeight()));
        userPanel.add(accountButton);
        topBar.add(userPanel, BorderLayout.EAST);
        workspace.add(topBar, BorderLayout.NORTH);
        root.add(workspace, BorderLayout.CENTER);

        // ---------- 内容区 ----------
        contentLayout = new CardLayout();
        contentPanel = new JPanel(contentLayout);

        itemListPanel = new ItemListPanel(this);
        contentPanel.add(itemListPanel, CONTENT_ITEM_LIST);

        itemPublishPanel = new ItemPublishPanel(this);
        contentPanel.add(CampusTheme.page(itemPublishPanel, "分享一件闲置", "完善物品信息，让需要它的同学更快找到你。"), CONTENT_ITEM_PUBLISH);

        itemManagePanel = new ItemManagePanel(this);
        contentPanel.add(CampusTheme.page(itemManagePanel, "我的物品", "管理已发布的物品，及时更新信息与上架状态。"), CONTENT_ITEM_MANAGE);

        favoritePanel = new FavoritePanel(this);
        contentPanel.add(CampusTheme.page(favoritePanel, "心动收藏夹", "把喜欢的好物留在这里，下次回来继续发现。"), CONTENT_FAVORITES);

        txPanel = new TransactionPanel(this);
        contentPanel.add(CampusTheme.page(txPanel, "流转记录", "发起意向 → 卖家同意 → 确认完成 → 双方评价。"), CONTENT_TX);

        statsPanel = new StatisticsPanel(this);
        contentPanel.add(CampusTheme.page(statsPanel, "校园绿色足迹", "查看真实流转数据，记录资源循环带来的改变。"), CONTENT_STATS);

        // 管理员面板仅在管理员登录时构建（减少普通用户的 UI 负担）
        adminPanel = user.isAdmin() ? new AdminPanel(this) : null;
        if (adminPanel != null) {
            contentPanel.add(CampusTheme.page(adminPanel, "平台管理", "维护用户、物品和分类，让校园流转有序进行。"), CONTENT_ADMIN);
        }

        workspace.add(contentPanel, BorderLayout.CENTER);
        return root;
    }

    /** 直接为大厅中选中的物品发起意向。 @param item 选中的在售物品 */
    public void initiateTransaction(Item item) {
        if (currentUser == null || txPanel == null) return;
        txPanel.initiateForItem(item);
    }

    private void addNavigation(JPanel panel, String key, String text, CampusIcon.Kind icon, Runnable action) {
        JButton button = new JButton(text);
        button.putClientProperty("campus.nav", true);
        button.setForeground(CampusTheme.MUTED);
        button.setIcon(new CampusIcon(icon, 19, null));
        button.setIconTextGap(12);
        button.setFont(CampusTheme.font(Font.PLAIN, 14));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMaximumSize(new Dimension(158, 44));
        button.setPreferredSize(new Dimension(158, 44));
        button.setMinimumSize(new Dimension(158, 44));
        button.addActionListener(e -> action.run());
        navigation.put(key, button);
        panel.add(button);
        panel.add(Box.createVerticalStrut(4));
    }

    private void showContent(String key) {
        contentLayout.show(contentPanel, key);
        navigation.forEach((name, button) -> {
            button.putClientProperty("campus.selected", name.equals(key));
            button.repaint();
        });
        JButton active = navigation.get(key);
        if (active != null) {
            breadcrumb.setText(active.getText() + "  ›  " + (CONTENT_ITEM_LIST.equals(key) ? "浏览闲置" : "校园资源循环"));
            breadcrumb.setIcon(active.getIcon());
        }
        refreshCredit();
    }

    private void refreshCredit() {
        User sessionUser = currentUser;
        if (sessionUser == null || refreshingCredit) return;
        refreshingCredit = true;
        new javax.swing.SwingWorker<User, Void>() {
            @Override
            protected User doInBackground() {
                return new com.lowcarbon.service.UserService().findById(sessionUser.getUserId());
            }

            @Override
            protected void done() {
                refreshingCredit = false;
                if (currentUser != sessionUser) return;
                try {
                    User latest = get();
                    if (latest != null) {
                        sessionUser.setCreditScore(latest.getCreditScore());
                        creditLabel.setText("信用分 " + latest.getCreditScore());
                    }
                } catch (Exception ex) {
                    java.util.logging.Logger.getLogger(MainFrame.class.getName())
                            .fine("刷新信用分失败: " + ex.getMessage());
                }
            }
        }.execute();
    }
}
