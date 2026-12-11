package data.GUI;

public class HangHoaGUI extends BaseTableGUI {

    public HangHoaGUI(QuanLyContext ctx) {
        super(ctx);
    }

    @Override protected String getTableKey()         { return "HangHoa"; }
    @Override protected String getSqlTableName()     { return "HangHoa"; }
    @Override protected String getPrimaryKeyColumn() { return "MaHangHoa"; }
}
