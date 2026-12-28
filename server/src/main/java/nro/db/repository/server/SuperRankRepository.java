package nro.db.repository.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import nro.db.LocalManager;
import nro.db.LocalResultSet;
import nro.db.codec.JsonCodec;
import nro.domain.player.Player;
import nro.domain.pvp.tournament.SuperRankBuilder;
import nro.domain.pvp.tournament.SuperRankMatch;
import nro.utils.Logger;
import nro.utils.TimeUtil;
import nro.utils.Util;

/**
 * Repository for {@code nrobakhi_sv1.super_rank} (explicit columns, Gson codec).
 */
public final class SuperRankRepository {

    private static final String SUPER_RANK_COLUMNS =
            "id, player_id, name, rank, last_pk_time, last_reward_time, ticket, win_streak, win, lose, history, info";

    private static final String SELECT_IN_RANK_RANGE =
            "SELECT " + SUPER_RANK_COLUMNS + " FROM super_rank WHERE rank <= ? AND rank > 0 ORDER BY rank DESC LIMIT ?";

    private static final String SELECT_BY_EXACT_RANK =
            "SELECT " + SUPER_RANK_COLUMNS + " FROM super_rank WHERE rank = ? LIMIT 1";

    private static final String SELECT_TOP_RANKS =
            "SELECT " + SUPER_RANK_COLUMNS + " FROM super_rank WHERE rank > 0 ORDER BY rank ASC LIMIT ?";

    private static final String SELECT_AROUND_RANK =
            "SELECT " + SUPER_RANK_COLUMNS + " FROM super_rank WHERE rank > ? AND rank < ? ORDER BY rank ASC LIMIT 4";

    private static final String SELECT_BY_PLAYER_ID =
            "SELECT " + SUPER_RANK_COLUMNS + " FROM super_rank WHERE player_id = ?";

    private static final String SELECT_RANK_BY_PLAYER =
            "SELECT rank FROM super_rank WHERE player_id = ?";

    private static final String SELECT_MAX_RANK =
            "SELECT rank FROM super_rank ORDER BY rank DESC LIMIT 1";

    private static final String INSERT_SUPER_RANK =
            "INSERT INTO super_rank (player_id, rank, name, info, last_pk_time, last_reward_time, ticket, win_streak, win, lose, history) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String UPDATE_SUPER_RANK =
            "UPDATE super_rank SET rank = ?, name = ?, info = ?, last_pk_time = ?, last_reward_time = ?, "
            + "ticket = ?, win_streak = ?, win = ?, lose = ?, history = ? WHERE player_id = ?";

    private static final String UPDATE_PLAYER_INVENTORY =
            "UPDATE player SET data_inventory = ? WHERE id = ?";

    private SuperRankRepository() {
    }

    public static List<SuperRankBuilder> getPlayerListInRankRange(int rank, int limit) {
        List<SuperRankBuilder> list = new ArrayList<>();
        try {
            LocalResultSet rs = LocalManager.executeServerQuery(SELECT_IN_RANK_RANGE, Math.max(rank, 10), limit);
            while (rs.next()) {
                list.add(readData(rs));
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        try {
            int rand = random(rank);
            if (rand != -1) {
                LocalResultSet rs = LocalManager.executeServerQuery(SELECT_BY_EXACT_RANK, rand);
                if (rs.first()) {
                    list.add(readData(rs));
                }
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        Collections.reverse(list);
        return list;
    }

    public static List<SuperRankBuilder> getPlayerListInRank(int rank, int limit) {
        List<SuperRankBuilder> list = new ArrayList<>();
        try {
            LocalResultSet rs = LocalManager.executeServerQuery(SELECT_TOP_RANKS, limit);
            while (rs.next()) {
                list.add(readData(rs));
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        try {
            if (rank > 100) {
                LocalResultSet rs = LocalManager.executeServerQuery(SELECT_AROUND_RANK, rank - 3, rank + 2);
                while (rs.next()) {
                    list.add(readData(rs));
                }
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        return list;
    }

    public static int random(int rank) {
        if (rank > 10000) {
            return Util.nextInt(6666, 10000);
        } else if (rank > 6666) {
            return Util.nextInt(3333, 6666);
        } else if (rank > 3333) {
            return Util.nextInt(1000, 3333);
        } else if (rank > 1000) {
            return Util.nextInt(666, 1000);
        } else if (rank > 666) {
            return Util.nextInt(333, 666);
        } else if (rank > 333) {
            return Util.nextInt(100, 333);
        }
        return -1;
    }

    public static SuperRankBuilder readData(LocalResultSet rs) throws Exception {
        SuperRankBuilder builder = new SuperRankBuilder();
        if (rs == null) {
            return builder;
        }
        builder.setId(rs.getInt("player_id"));
        builder.setName(rs.getString("name"));
        builder.setRank(rs.getInt("rank"));
        builder.setLastPKTime(rs.getLong("last_pk_time"));
        builder.setLastTimeReward(rs.getLong("last_reward_time"));
        builder.setTicket(rs.getInt("ticket"));

        StringBuilder text = new StringBuilder();
        JsonObject info = JsonCodec.parseObject(rs.getString("info"));
        if (!info.isEmpty()) {
            builder.setHead(JsonCodec.getInt(info.get("head"), -1));
            builder.setBody(JsonCodec.getInt(info.get("body"), -1));
            builder.setLeg(JsonCodec.getInt(info.get("leg"), -1));
            text.append("HP: ").append(Util.formatNumber(JsonCodec.getLong(info.get("hp"), 0L))).append("\n");
            text.append("Sức đánh: ").append(Util.formatNumber(JsonCodec.getLong(info.get("dame"), 0L))).append("\n");
            text.append("Giáp: ").append(Util.formatNumber(JsonCodec.getLong(info.get("def"), 0L))).append("\n");
        }

        JsonArray historyList = JsonCodec.parseArray(rs.getString("history"));
        if (!historyList.isEmpty()) {
            text.append(rs.getInt("win")).append(":").append(rs.getInt("lose"));
            for (JsonElement el : historyList) {
                JsonObject history = el.isJsonObject() ? el.getAsJsonObject()
                        : (el.isJsonPrimitive() ? JsonCodec.parseObject(el.getAsString()) : null);
                if (history != null && !history.isEmpty()) {
                    text.append("\n")
                            .append(JsonCodec.getString(history.get("event"), ""))
                            .append(" ")
                            .append(TimeUtil.getTimeLeft(JsonCodec.getLong(history.get("timestamp"), 0L)));
                }
            }
        } else {
            text.append("Thắng/Thua: ").append(rs.getInt("win")).append("/").append(rs.getInt("lose"));
        }

        builder.setInfo(text.toString());
        return builder;
    }

    public static void updatePlayer(Player player) {
        if (player != null && player.idMark.isLoadedAllDataPlayer()) {
            try {
                JsonArray inv = new JsonArray();
                inv.add(player.inventory.gold);
                inv.add(player.inventory.gem);
                inv.add(player.inventory.ruby);
                inv.add(player.inventory.coupon);
                inv.add(player.inventory.event);
                updateData(player);
                LocalManager.executeServerUpdate(UPDATE_PLAYER_INVENTORY, inv.toString(), player.id);
            } catch (Exception e) {
                Logger.logException(SuperRankRepository.class, e);
            }
        }
    }

    public static void loadData(Player player) {
        try {
            LocalResultSet rs = LocalManager.executeServerQuery(SELECT_BY_PLAYER_ID, player.id);
            if (rs.first()) {
                player.superRank.rank = rs.getInt("rank");
                player.superRank.lastPKTime = rs.getLong("last_pk_time");
                player.superRank.lastRewardTime = rs.getLong("last_reward_time");
                player.superRank.ticket = rs.getInt("ticket");
                player.superRank.winStreak = rs.getInt("win_streak");
                player.superRank.win = rs.getInt("win");
                player.superRank.lose = rs.getInt("lose");

                JsonArray history = JsonCodec.parseArray(rs.getString("history"));
                for (JsonElement el : history) {
                    JsonObject obj = el.isJsonObject() ? el.getAsJsonObject()
                            : (el.isJsonPrimitive() ? JsonCodec.parseObject(el.getAsString()) : null);
                    if (obj != null && !obj.isEmpty()) {
                        player.superRank.history.add(JsonCodec.getString(obj.get("event"), ""));
                        player.superRank.lastTime.add(JsonCodec.getLong(obj.get("timestamp"), 0L));
                    }
                }
            }
            if (Util.isAfterMidnight(player.superRank.lastPKTime)) {
                if (player.superRank.ticket < 3) {
                    player.superRank.ticket++;
                }
                player.superRank.lastPKTime = System.currentTimeMillis();
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
    }

    public static int getRank(int playerId) {
        try {
            LocalResultSet rs = LocalManager.executeServerQuery(SELECT_RANK_BY_PLAYER, playerId);
            if (rs.first()) {
                return rs.getInt("rank");
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        return getCurrentHighestRank() + 1;
    }

    public static int getCurrentHighestRank() {
        try {
            LocalResultSet rs = LocalManager.executeServerQuery(SELECT_MAX_RANK);
            if (rs.first()) {
                return rs.getInt("rank");
            }
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
        return 0;
    }

    public static void insertData(Player player) {
        JsonArray historyList = new JsonArray();
        for (int i = 0; i < player.superRank.history.size(); i++) {
            JsonObject history = new JsonObject();
            history.addProperty("event", player.superRank.history.get(i));
            history.addProperty("timestamp", player.superRank.lastPKTime);
            historyList.add(history);
        }
        JsonObject info = buildInfoJson(player);
        try {
            LocalManager.executeServerUpdate(INSERT_SUPER_RANK,
                    player.id,
                    player.superRank.rank,
                    player.name,
                    info.toString(),
                    player.superRank.lastPKTime,
                    player.superRank.lastRewardTime,
                    player.superRank.ticket,
                    player.superRank.winStreak,
                    player.superRank.win,
                    player.superRank.lose,
                    historyList.toString());
            Logger.successln(player.name + ": Data inserted successfully....");
        } catch (Exception e) {
            Logger.logException(SuperRankRepository.class, e);
        }
    }

    public static void updateData(Player player) {
        JsonArray historyList = new JsonArray();
        for (int i = 0; i < player.superRank.history.size(); i++) {
            JsonObject history = new JsonObject();
            history.addProperty("event", player.superRank.history.get(i));
            long ts = i < player.superRank.lastTime.size() ? player.superRank.lastTime.get(i) : player.superRank.lastPKTime;
            history.addProperty("timestamp", ts);
            historyList.add(history);
        }
        JsonObject info = buildInfoJson(player);
        try {
            LocalManager.executeServerUpdate(UPDATE_SUPER_RANK,
                    player.superRank.rank,
                    player.name,
                    info.toString(),
                    player.superRank.lastPKTime,
                    player.superRank.lastRewardTime,
                    player.superRank.ticket,
                    player.superRank.winStreak,
                    player.superRank.win,
                    player.superRank.lose,
                    historyList.toString(),
                    player.id);
            Logger.successln(Logger.PURPLE + player.name + ": Data update successfully....");
        } catch (Exception e) {
            Logger.logException(SuperRankMatch.class, e);
        }
    }

    private static JsonObject buildInfoJson(Player player) {
        JsonObject info = new JsonObject();
        info.addProperty("head", player.getHead());
        info.addProperty("body", player.getBody());
        info.addProperty("leg", player.getLeg());
        info.addProperty("hp", player.nPoint.hpMax);
        info.addProperty("dame", player.nPoint.dame);
        info.addProperty("def", player.nPoint.def);
        return info;
    }
}
