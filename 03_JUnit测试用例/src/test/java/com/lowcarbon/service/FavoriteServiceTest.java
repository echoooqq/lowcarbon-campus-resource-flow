package com.lowcarbon.service;

import com.lowcarbon.dao.FavoriteDao;
import com.lowcarbon.dao.ItemDao;
import com.lowcarbon.dao.UserDao;
import com.lowcarbon.entity.Favorite;
import com.lowcarbon.entity.Item;
import com.lowcarbon.entity.ItemStatus;
import com.lowcarbon.entity.TradeType;
import com.lowcarbon.entity.User;
import com.lowcarbon.entity.UserRole;
import com.lowcarbon.exception.BusinessException;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * FavoriteService 单元测试（Fake DAO 隔离数据库）。
 *
 * @author lowcarbon-team
 * @since 2027-01-01
 */
public class FavoriteServiceTest {

    private FavoriteService service;
    private FakeFavoriteDao fakeFavoriteDao;
    private FakeUserDao fakeUserDao;
    private FakeItemDao fakeItemDao;

    private Long userId;
    private Long itemId;
    private Long item2Id;

    @Before
    public void setUp() {
        fakeFavoriteDao = new FakeFavoriteDao();
        fakeUserDao = new FakeUserDao();
        fakeItemDao = new FakeItemDao();
        service = new FavoriteService(fakeFavoriteDao, fakeUserDao, fakeItemDao);

        User u = new User("alice", "h", "s");
        u.setRole(UserRole.USER);
        u.setCreateTime(System.currentTimeMillis());
        userId = fakeUserDao.insert(u);

        Item item = new Item(userId, "教材", 1L, null, 10.0, TradeType.SELL);
        item.setStatus(ItemStatus.ON_SALE);
        item.setPublishTime(System.currentTimeMillis());
        itemId = fakeItemDao.insert(item);

        Item item2 = new Item(userId, "台灯", 1L, null, 20.0, TradeType.SELL);
        item2.setStatus(ItemStatus.ON_SALE);
        item2.setPublishTime(System.currentTimeMillis());
        item2Id = fakeItemDao.insert(item2);
    }

    // ==================== 收藏 ====================

    @Test
    public void testAddFavorite_Success() {
        service.addFavorite(userId, itemId);

        assertTrue(service.isFavorited(userId, itemId));
        assertEquals(1, service.countFavorites(userId));
    }

    @Test
    public void testAddFavorite_DuplicateRejected() {
        service.addFavorite(userId, itemId);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.addFavorite(userId, itemId));
        assertTrue(ex.getMessage().contains("已收藏"));
    }

    @Test
    public void testAddFavorite_UserNotExist() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.addFavorite(99999L, itemId));
        assertTrue(ex.getMessage().contains("用户不存在"));
    }

    @Test
    public void testAddFavorite_ItemNotExist() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.addFavorite(userId, 99999L));
        assertTrue(ex.getMessage().contains("物品不存在"));
    }

    @Test
    public void testAddFavorite_NullArgs() {
        assertThrows(BusinessException.class, () -> service.addFavorite(null, itemId));
        assertThrows(BusinessException.class, () -> service.addFavorite(userId, null));
    }

    // ==================== 取消收藏 ====================

    @Test
    public void testRemoveFavorite_Success() {
        service.addFavorite(userId, itemId);

        service.removeFavorite(userId, itemId);

        assertFalse(service.isFavorited(userId, itemId));
        assertEquals(0, service.countFavorites(userId));
    }

    @Test
    public void testRemoveFavorite_NotFavoritedRejected() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.removeFavorite(userId, itemId));
        assertTrue(ex.getMessage().contains("尚未收藏"));
    }

    @Test
    public void testRemoveFavorite_NullArgs() {
        assertThrows(BusinessException.class, () -> service.removeFavorite(null, itemId));
        assertThrows(BusinessException.class, () -> service.removeFavorite(userId, null));
    }

    // ==================== 查询 ====================

    @Test
    public void testIsFavorited_FalseInitially() {
        assertFalse(service.isFavorited(userId, itemId));
        assertFalse(service.isFavorited(null, itemId));
        assertFalse(service.isFavorited(userId, null));
    }

    @Test
    public void testListFavorites_OrderedByCreateTimeDesc() {
        fakeFavoriteDao.insert(new Favorite(userId, itemId, 1000L));
        fakeFavoriteDao.insert(new Favorite(userId, item2Id, 2000L));

        List<Item> favorites = service.listFavorites(userId);

        assertEquals(2, favorites.size());
        assertEquals(item2Id, favorites.get(0).getItemId());
        assertEquals(itemId, favorites.get(1).getItemId());
    }

    @Test
    public void testListFavorites_SkipsDeletedItem() {
        fakeFavoriteDao.insert(new Favorite(userId, itemId, 1000L));
        fakeFavoriteDao.insert(new Favorite(userId, item2Id, 2000L));
        fakeItemDao.delete(item2Id);

        List<Item> favorites = service.listFavorites(userId);

        assertEquals(1, favorites.size());
        assertEquals(itemId, favorites.get(0).getItemId());
    }

    @Test
    public void testListFavorites_NullUser() {
        assertTrue(service.listFavorites(null).isEmpty());
        assertTrue(service.listFavorites(userId).isEmpty());
    }

    @Test
    public void testCountFavorites_NullUser() {
        assertEquals(0, service.countFavorites(null));
    }

    // ==================== Fake DAO ====================

    private static class FakeFavoriteDao implements FavoriteDao {
        private final Map<String, Favorite> store = new HashMap<>();
        private long nextId = 1;

        private static String key(Long userId, Long itemId) {
            return userId + ":" + itemId;
        }

        @Override
        public boolean exists(Long userId, Long itemId) {
            return userId != null && itemId != null && store.containsKey(key(userId, itemId));
        }

        @Override
        public Long insert(Favorite favorite) {
            Long id = nextId++;
            favorite.setFavoriteId(id);
            store.put(key(favorite.getUserId(), favorite.getItemId()), favorite);
            return id;
        }

        @Override
        public void delete(Long userId, Long itemId) {
            if (userId != null && itemId != null) {
                store.remove(key(userId, itemId));
            }
        }

        @Override
        public List<Long> findItemIdsByUser(Long userId) {
            List<Favorite> list = new ArrayList<>();
            if (userId != null) {
                for (Favorite f : store.values()) {
                    if (userId.equals(f.getUserId())) {
                        list.add(f);
                    }
                }
            }
            list.sort(Comparator.comparingLong(Favorite::getCreateTime).reversed());
            List<Long> ids = new ArrayList<>();
            for (Favorite f : list) {
                ids.add(f.getItemId());
            }
            return ids;
        }

        @Override
        public int countByUser(Long userId) {
            return findItemIdsByUser(userId).size();
        }
    }

    private static class FakeUserDao implements UserDao {
        private final Map<Long, User> store = new HashMap<>();
        private long nextId = 1;

        @Override public User findById(Long userId) { return userId == null ? null : store.get(userId); }
        @Override public User findByUsername(String un) { return null; }
        @Override public List<User> findAll() { return new ArrayList<>(store.values()); }
        @Override public Long insert(User u) { Long id = nextId++; u.setUserId(id); store.put(id, u); return id; }
        @Override public void update(User u) { if (u.getUserId() != null) store.put(u.getUserId(), u); }
        @Override public void delete(Long id) { store.remove(id); }
        @Override public int count() { return store.size(); }
    }

    private static class FakeItemDao implements ItemDao {
        private final Map<Long, Item> store = new HashMap<>();
        private long nextId = 1;

        @Override public Item findById(Long id) { return id == null ? null : store.get(id); }
        @Override public List<Item> findAll() { return new ArrayList<>(store.values()); }
        @Override public List<Item> findByPublisherId(Long pid) { return new ArrayList<>(); }
        @Override public List<Item> findByCategoryId(Long cid) { return new ArrayList<>(); }
        @Override public List<Item> findByStatus(ItemStatus s) { return new ArrayList<>(); }
        @Override public List<Item> findByKeyword(String kw) { return new ArrayList<>(); }
        @Override public Long insert(Item i) { Long id = nextId++; i.setItemId(id); store.put(id, i); return id; }
        @Override public void update(Item i) { if (i.getItemId() != null) store.put(i.getItemId(), i); }
        @Override public void delete(Long id) { store.remove(id); }
        @Override public List<Item> findByPriceRange(double a, double b) { return new ArrayList<>(); }
        @Override public List<Item> search(String k, Long c, double a, double b, ItemStatus s) {
            return new ArrayList<>();
        }
        @Override public void updateStatus(Long id, ItemStatus s) {
            Item it = store.get(id);
            if (it != null) it.setStatus(s);
        }
        @Override public int count() { return store.size(); }
    }
}
