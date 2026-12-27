package nro.db.repository.common;

import java.sql.Connection;
import java.util.List;
import nro.db.ShopDAO;
import nro.domain.shop.Shop;

/**
 * Repository for {@code shop}, {@code tab_shop}, {@code item_shop}, {@code item_shop_option}.
 */
public final class ShopRepository {

    private ShopRepository() {
    }

    public static List<Shop> loadShops(Connection commonCon) {
        return ShopDAO.getShops(commonCon);
    }
}
