package nro.domain.shop.consign;

import java.util.ArrayList;
import java.util.List;
import nro.db.repository.server.ConsignShopRepository;

/**
 *
 * @author By Mr Blue
 *
 */
public class ConsignShopManager {

    private static ConsignShopManager instance;

    public static ConsignShopManager gI() {
        if (instance == null) {
            instance = new ConsignShopManager();
        }
        return instance;
    }

    public long lastTimeUpdate;

    public String[] tabName = {"Áo Quần", "Găng Tay", "Phụ Kiện", "Linh tinh", ""};

    public List<ConsignItem> listItem = new ArrayList<>();

    public void save() {
        ConsignShopRepository.saveAll(this.listItem);
    }
}
