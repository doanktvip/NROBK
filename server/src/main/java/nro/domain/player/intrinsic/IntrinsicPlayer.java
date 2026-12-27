package nro.domain.player.intrinsic;
import nro.domain.player.IntrinsicService;

public class IntrinsicPlayer {

    public byte countOpen;

    public Intrinsic intrinsic;

    public IntrinsicPlayer() {
        this.intrinsic = IntrinsicService.gI().getIntrinsicById(0);
    }

    public void dispose() {
        this.intrinsic = null;
    }
}
