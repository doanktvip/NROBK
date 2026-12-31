package nro.domain.boss;

import lombok.Builder;
import lombok.Data;

@Data
@Builder(toBuilder = true)
public class BossData {

    private String name;

    private byte gender;

    private short[] outfit;

    private long dame;

    private long[] hp;

    @Builder.Default
    private int[] mapJoin = new int[0];

    @Builder.Default
    private int[][] skillTemp = new int[0][0];

    @Builder.Default
    private String[] textS = new String[0];

    @Builder.Default
    private String[] textM = new String[0];

    @Builder.Default
    private String[] textE = new String[0];

    private int secondsRest;

    @Builder.Default
    private AppearType typeAppear = AppearType.DEFAULT_APPEAR;

    private int[] bossesAppearTogether;
}
