package com.lowcarbon.dao;

import com.lowcarbon.config.DatabaseManager;
import com.lowcarbon.dao.impl.FavoriteDaoImpl;
import com.lowcarbon.dao.impl.ItemDaoImpl;
import com.lowcarbon.dao.impl.UserDaoImpl;
import com.lowcarbon.entity.Favorite;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemStatus;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.entity.User;
import com.lowcarbon.entity.UserRole;
import com.lowcarbon.exception.DaoException;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

/**
 * FavoriteDao 单元测试（真实 SQLite 文件数据库）。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class FavoriteDaoTest {

    static {
        System.setProperty("lowcarbon.db.path", "lowcarbon_unit_test.db");
    }

    private static FavoriteDao dao;
    private static UserDao userDao;
    private static ItemDao itemDao;

    private static Long userId;
    private static Long otherUserId;
    private static Long itemId;
    private static Long item2Id;

    @BeforeClass
    public static void setUpClass() {
        dao = new FavoriteDaoImpl();
        userDao = new UserDaoImpl();
        itemDao = new ItemDaoImpl();
    }

    @Before
    public void setUp() {
        prepareFixtures();
    }

    /** 重置数据库并准备收藏者、另一个发布者及两件物品。 */
    private static void prepareFixtures() {
        DatabaseManager.resetForTest();

        User u = new User("fav_user", "h", "s");
        u.setRole(UserRole.USER);
        u.setCreateTime(System.currentTimeMillis());
        userId = userDao.insert(u);

        User other = new User("fav_owner", "h2", "s2");
        other.setRole(UserRole.USER);
        other.setCreateTime(System.currentTimeMillis());
        otherUserId = userDao.insert(other);

        // 分类使用 schema 预置的"教材"（ID=1）
        Item item = new Item(otherUserId, "收藏测试物品", 1L, null, 10.0, TradeType.SELL);
        item.setStatus(ItemStatus.ON_SALE);
        item.setPublishTime(System.currentTimeMillis());
        itemId = itemDao.insert(item);

        Item item2 = new Item(otherUserId, "第二件物品", 1L, null, 20.0, TradeType.SELL);
        item2.setStatus(ItemStatus.ON_SALE);
        item2.setPublishTime(System.currentTimeMillis());
        item2Id = itemDao.insert(item2);
    }

    // ==================== exists ====================

    @Test
    public void testExists_NotFavorited() {
        assertFalse(dao.exists(userId, itemId));
    }

    @Test
    public void testExists_NullArgs() {
        assertFalse(dao.exists(null, itemId));
        assertFalse(dao.exists(userId, null));
    }

    @Test
    public void testInsertAndExists() {
        Favorite fav = new Favorite(userId, itemId, System.currentTimeMillis());

        Long id = dao.insert(fav);

        assertNotNull(id);
        assertEquals(id, fav.getFavoriteId());
        assertTrue(dao.exists(userId, itemId));
        assertFalse("其他用户不受影响", dao.exists(otherUserId, itemId));
    }

    @Test
    public void testInsert_DuplicateRejected() {
        dao.insert(new Favorite(userId, itemId, System.currentTimeMillis()));

        assertThrows(DaoException.class,
                () -> dao.insert(new Favorite(userId, itemId, System.currentTimeMillis())));
    }

    @Test
    public void testInsert_NullFavorite() {
        assertThrows(DaoException.class, () -> dao.insert(null));
    }

    // ==================== findItemIdsByUser ====================

    @Test
    public void testFindItemIdsByUser_OrderedByCreateTimeDesc() {
        dao.insert(new Favorite(userId, itemId, 1000L));
        dao.insert(new Favorite(userId, item2Id, 2000L));

        List<Long> ids = dao.findItemIdsByUser(userId);

        assertEquals(List.of(item2Id, itemId), ids);
    }

    @Test
    public void testFindItemIdsByUser_IsolatedByUser() {
        dao.insert(new Favorite(userId, itemId, 1000L));
        dao.insert(new Favorite(otherUserId, itemId, 2000L));
        dao.insert(new Favorite(otherUserId, item2Id, 3000L));

        List<Long> ids = dao.findItemIdsByUser(userId);

        assertEquals(1, ids.size());
        assertEquals(itemId, ids.get(0));
    }

    @Test
    public void testFindItemIdsByUser_NullOrEmpty() {
        assertTrue(dao.findItemIdsByUser(null).isEmpty());
        assertTrue(dao.findItemIdsByUser(otherUserId).isEmpty());
    }

    // ==================== delete ====================

    @Test
    public void testDelete() {
        dao.insert(new Favorite(userId, itemId, System.currentTimeMillis()));

        dao.delete(userId, itemId);

        assertFalse(dao.exists(userId, itemId));
    }

    @Test
    public void testDelete_NotExistIsNoop() {
        dao.delete(userId, itemId);
        dao.delete(null, null);
        assertFalse(dao.exists(userId, itemId));
    }

    // ==================== countByUser ====================

    @Test
    public void testCountByUser() {
        assertEquals(0, dao.countByUser(userId));
        assertEquals(0, dao.countByUser(null));

        dao.insert(new Favorite(userId, itemId, 1000L));
        dao.insert(new Favorite(userId, item2Id, 2000L));
        assertEquals(2, dao.countByUser(userId));

        dao.delete(userId, itemId);
        assertEquals(1, dao.countByUser(userId));
    }

    // ==================== 外键级联 ====================

    @Test
    public void testDeleteItem_CascadesFavorite() {
        dao.insert(new Favorite(userId, item2Id, System.currentTimeMillis()));

        itemDao.delete(item2Id);

        assertFalse("物品被删除后收藏记录应级联删除", dao.exists(userId, item2Id));
        assertEquals(0, dao.countByUser(userId));
    }

    @Test
    public void testDeleteUser_CascadesFavorite() {
        dao.insert(new Favorite(userId, itemId, System.currentTimeMillis()));

        userDao.delete(userId);

        assertFalse("用户被删除后收藏记录应级联删除", dao.exists(userId, itemId));
    }
}
