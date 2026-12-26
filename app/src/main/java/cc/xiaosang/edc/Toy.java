package cc.xiaosang.edc;

enum Toy {
    SLIDE("磁吸推牌", "上下推动，逐档吸附", "档位", new int[]{3, 5, 7, 9}, "档"),
    KEY("机械按键", "按下触发，松开感受回弹", "回弹", new int[]{0, 50, 80, 100}, "%"),
    SPINNER("指尖陀螺", "顺逆拨动叶片，松开续转，按住刹停", "续转", new int[]{1, 2, 3, 5}, "秒"),
    PRESS("双簧压机", "按住或向下压，松手看双簧上下弹动", "回弹", new int[]{2,3,4,5}, "次"),
    RETURN("回拨转盘", "顺时针拧紧，松手逐格倒转", "回程", new int[]{65, 90, 120, 160}, "ms"),
    SHUTTLE("弹簧滑块", "按住蓄力或上下推，松手回弹", "回弹", new int[]{2,3,4,5}, "次"),
    TORSION("扭簧拨杆", "按住或向两侧拨，松手让拨杆往复摆动", "回弹", new int[]{2,3,4,5}, "次"),
    DIAL("分档旋钮", "正反转动外圈，每四格一记重音", "齿数", new int[]{12, 24, 36, 48}, "齿"),
    RECOIL("回弹旋钮", "向两侧拧紧，松手回中，途中可接住", "回程", new int[]{240,400,600,900}, "ms"),
    FLYWHEEL("飞轮旋钮", "慢转逐格，快拨滑行，轻按刹停", "滑行", new int[]{1,2,3,4}, "秒"),
    RATCHET("单向棘轮", "沿箭头转动，反拨会卡住", "方向", new int[]{1, -1}, ""),
    GEARS("双联齿轮", "转动任意一轮，另一轮反向跟随", "齿数", new int[]{12, 16, 20, 24}, "齿"),
    PENDULUM("重力摆锤", "拖开摆锤再松手，经过中心时敲响", "摆长", new int[]{85, 105, 120, 135}, ""),
    STICK("回中摇杆", "推向边缘换向，松手自动回中", "方向", new int[]{4, 6, 8, 12}, "向"),
    BOLT("弹簧栓笔", "下拉再右推锁住，向左拨开弹回", "回程", new int[]{80, 120, 180, 240}, "ms"),
    POP("气泡板", "点按或划过气泡，全部按下后自动翻面", "阵列", new int[]{2, 3, 4, 5}, "排"),
    ROLLS("三联滚轮", "分别上下搓动三只滚轮，松开落齿", "齿距", new int[]{22, 30, 38, 46}, "");

    static final int MIN_WIDTH = 30, MAX_WIDTH = 60, DEFAULT_WIDTH = 40;

    final String name, hint, option, unit;
    final int[] choices;
    Toy(String name, String hint, String option, int[] choices, String unit) {
        this.name=name; this.hint=hint; this.option=option; this.choices=choices; this.unit=unit;
    }
    int initial() { return this == RATCHET ? 1 : choices[1]; }
    boolean dial() { return this==DIAL || this==RECOIL || this==FLYWHEEL; }
    boolean spring() { return this==PRESS || this==SHUTTLE || this==TORSION; }
    int frameHeight() {
        return switch(this) {
            case PRESS, SHUTTLE, TORSION -> 524;
            case SLIDE -> 415;
            case BOLT -> 384;
            default -> 348;
        };
    }
    String dialTitle() { return this==RECOIL?"回弹":this==FLYWHEEL?"飞轮":"分档"; }
    String label(int value) {
        if(this==RATCHET) return value==1?"顺时针":"逆时针";
        return value==0?"关":value+unit;
    }
    static Toy restore(String name,String oldMode) {
        if("DIAL".equals(name)) {
            if("SPRING".equals(oldMode)) return RECOIL;
            if("FLY".equals(oldMode)) return FLYWHEEL;
        }
        try { return valueOf(name); }
        catch(IllegalArgumentException ignored) { return DIAL; }
    }
    static int rollerFrame(double position) {
        // In the rendered sequence frame 01 moves the center ridge down 10 px.
        return Math.floorMod((int)Math.round(position*12),12);
    }
    static int width(int ms) { return ms >= MIN_WIDTH && ms <= MAX_WIDTH ? ms : DEFAULT_WIDTH; }
    static double ratchet(double position, double delta, int sign, int tooth) {
        return sign > 0 ? Math.max(tooth,position+delta) : Math.min(tooth,position+delta);
    }
    static int sector(double x,double y,int divisions) {
        return Math.floorMod((int)Math.round(Math.atan2(y,x)*divisions/(2*Math.PI)),divisions);
    }
    static double gearTurn(double angle, boolean small) { return small ? -angle*3/4 : angle; }
}
