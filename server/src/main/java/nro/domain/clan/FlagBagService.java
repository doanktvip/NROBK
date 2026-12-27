package nro.domain.clan;

import java.util.ArrayList;
import java.util.List;
import nro.app.Manager;
import nro.db.repository.common.ClanFlagRepository;
import nro.domain.player.Player;
import nro.domain.player.system.Template.FlagBag;
import nro.network.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * @author By Mr Blue
 *
 */
public class FlagBagService {

    private static final Logger LOG = LoggerFactory.getLogger(FlagBagService.class);

    private final List<FlagBag> flagClan = new ArrayList<>();
    private static FlagBagService i;

    public static FlagBagService gI() {
        if (i == null) {
            i = new FlagBagService();
        }
        return i;
    }

    public void clearCache() {
        flagClan.clear();
    }

    public void sendIconFlagChoose(Player player, int id) {
        FlagBag fb = getFlagBag(id);
        if (fb != null) {
            Message msg;
            try {
                msg = new Message(-62);
                msg.writer().writeByte(fb.id);
                msg.writer().writeByte(fb.iconEffect.length + 1);
                msg.writer().writeShort(fb.iconId);
                for (Short iconId : fb.iconEffect) {
                    msg.writer().writeShort(iconId);
                }
                player.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                LOG.error("Error sending icon flag choose id={}", id, e);
            }
        }
    }

    public void sendIconEffectFlag(Player player, int id) {
        FlagBag fb = getFlagBag(id);
        if (fb != null) {
            Message msg;
            try {
                msg = new Message(-63);
                msg.writer().writeByte(fb.id);
                msg.writer().writeByte(fb.iconEffect.length);
                for (Short iconId : fb.iconEffect) {
                    msg.writer().writeShort(iconId);
                }
                player.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                LOG.error("Error sending icon effect flag id={}", id, e);
            }
        }
    }

    public void sendListFlagClan(Player pl) {
        List<FlagBag> list = getFlagsForChooseClan();
        Message msg;
        try {
            msg = new Message(-46);
            msg.writer().writeByte(1); // type
            msg.writer().writeByte(list.size());
            for (FlagBag fb : list) {
                msg.writer().writeByte(fb.id);
                msg.writer().writeUTF(fb.name);
                msg.writer().writeInt(fb.gold);
                msg.writer().writeInt(fb.gem);
            }
            pl.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            LOG.error("Error sending list flag clan", e);
        }
    }

    public FlagBag getFlagBag(int id) {
        for (FlagBag fb : Manager.FLAGS_BAGS) {
            if (fb.id == id) {
                return fb;
            }
        }
        return null;
    }

    public ClanFlagRepository.ClanFlagTemplate getClanFlagTemplate(int flagBagId) {
        for (ClanFlagRepository.ClanFlagTemplate tpl : Manager.CLAN_FLAGS) {
            if (tpl.flagBagId() == flagBagId && tpl.active()) {
                return tpl;
            }
        }
        return null;
    }

    public List<FlagBag> getFlagsForChooseClan() {
        if (flagClan.isEmpty()) {
            if (!Manager.CLAN_FLAGS.isEmpty()) {
                for (ClanFlagRepository.ClanFlagTemplate tpl : Manager.CLAN_FLAGS) {
                    if (!tpl.active()) {
                        continue;
                    }
                    FlagBag fb = getFlagBag(tpl.flagBagId());
                    if (fb != null) {
                        flagClan.add(fb);
                    }
                }
            }
            if (flagClan.isEmpty()) {
                LOG.warn("Manager.CLAN_FLAGS is empty; falling back to legacy hardcoded clan flag IDs.");
                int[] flagsId = {0, 8, 7, 6, 5, 4, 3, 2, 1, 18, 17, 16, 15, 14, 13,
                    12, 11, 10, 9, 27, 26, 25, 24, 23, 36, 32, 33, 34, 35, 19, 22, 21, 20, 29, 37, 38,
                    69, 70, 71, 77, 78, 79
                };
                for (int id : flagsId) {
                    FlagBag fb = getFlagBag(id);
                    if (fb != null) {
                        flagClan.add(fb);
                    }
                }
            }
        }
        return flagClan;
    }
}
