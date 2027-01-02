package com.lowcarbon.dao;

import com.lowcarbon.config.DatabaseManager;
import com.lowcarbon.dao.impl.ItemDaoImpl;
import com.lowcarbon.dao.impl.ItemImageDaoImpl;
import com.lowcarbon.dao.impl.UserDaoImpl;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemImage;
import com.lowcarbon.entity.ItemStatus;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.entity.User;
import com.lowcarbon.entity.UserRole;
import com.lowcarbon.exception.DaoException;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * ItemImageDao 单元测试（真实 SQLite 文件数据库）。
 *
 * @author lowcarbon-team
 * @since 2027-01-02
 */
public class ItemImageDaoTest {

    static {
        System.setProperty("lowcarbon.db.path", "lowcarbon_unit_test.db");
    }

    private static ItemImageDao dao;
    private static UserDao userDao;
    private static ItemDao itemDao;

    private static Long itemId;

    @BeforeClass
    public static void setUpClass() {
        dao = new ItemImageDaoImpl();
        userDao = new UserDaoImpl();
        itemDao = new ItemDaoImpl();
    }

    @Before
    public void setUp() {
        DatabaseManager.resetForTest();
        itemId = prepareItem();
    }

    private static Long prepareItem() {
        User u = new User("img_owner", "h", "s");
        u.setRole(UserRole.USER);
        u.setCreateTime(System.currentTimeMillis());
        Long userId = userDao.insert(u);

        Item item = new Item(userId, "带图片的物品", 1L, null, 10.0, TradeType.SELL);
        item.setStatus(ItemStatus.ON_SALE);
        item.setPublishTime(System.currentTimeMillis());
        return itemDao.insert(item);
    }

    // ==================== findByItemId ====================

    @Test
    public void testFindByItemId_NotExist() {
        assertNull(dao.findByItemId(itemId));
        assertNull(dao.findByItemId(null));
    }

    // ==================== insert ====================

    @Test
    public void testInsertAndFind() {
        ItemImage img = new ItemImage(itemId, "abc.jpg", "photo.jpg", 12345L, 1000L);

        Long id = dao.insert(img);

        assertNotNull(id);
        assertEquals(id, img.getImageId());
        ItemImage found = dao.findByItemId(itemId);
        assertNotNull(found);
        assertEquals(id, found.getImageId());
        assertEquals(itemId, found.getItemId());
        assertEquals("abc.jpg", found.getFilePath());
        assertEquals("photo.jpg", found.getOriginalName());
        assertEquals(12345L, found.getSizeBytes());
        assertEquals(1000L, found.getCreateTime());
    }

    @Test
    public void testInsert_DuplicateItemRejected() {
        dao.insert(new ItemImage(itemId, "a.jpg", "a.jpg", 10L, 1L));

        assertThrows(DaoException.class,
                () -> dao.insert(new ItemImage(itemId, "b.jpg", "b.jpg", 20L, 2L)));
    }

    @Test
    public void testInsert_IncompleteRejected() {
        assertThrows(DaoException.class, () -> dao.insert(null));
        assertThrows(DaoException.class, () -> dao.insert(new ItemImage(null, "a.jpg", null, 1L, 1L)));
        assertThrows(DaoException.class, () -> dao.insert(new ItemImage(itemId, null, null, 1L, 1L)));
    }

    // ==================== updateByItemId ====================

    @Test
    public void testUpdateByItemId() {
        dao.insert(new ItemImage(itemId, "old.jpg", "old.jpg", 100L, 1000L));

        ItemImage updated = new ItemImage(itemId, "new.png", "new.png", 200L, 2000L);
        dao.updateByItemId(updated);

        ItemImage found = dao.findByItemId(itemId);
        assertEquals("new.png", found.getFilePath());
        assertEquals("new.png", found.getOriginalName());
        assertEquals(200L, found.getSizeBytes());
        assertEquals(2000L, found.getCreateTime());
    }

    @Test
    public void testUpdateByItemId_NullItemIdRejected() {
        assertThrows(DaoException.class, () -> dao.updateByItemId(new ItemImage(null, "a.jpg", null, 1L, 1L)));
        assertThrows(DaoException.class, () -> dao.updateByItemId(null));
    }

    // ==================== deleteByItemId ====================

    @Test
    public void testDeleteByItemId() {
        dao.insert(new ItemImage(itemId, "a.jpg", "a.jpg", 10L, 1L));

        dao.deleteByItemId(itemId);

        assertNull(dao.findByItemId(itemId));
    }

    @Test
    public void testDeleteByItemId_Noop() {
        dao.deleteByItemId(itemId);
        dao.deleteByItemId(null);
        assertNull(dao.findByItemId(itemId));
    }

    // ==================== 外键级联 ====================

    @Test
    public void testDeleteItem_CascadesImageRow() {
        dao.insert(new ItemImage(itemId, "a.jpg", "a.jpg", 10L, 1L));

        itemDao.delete(itemId);

        assertNull("物品被删除后图片记录应级联删除", dao.findByItemId(itemId));
    }
}
