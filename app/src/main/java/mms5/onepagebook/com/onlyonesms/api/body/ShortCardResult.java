package mms5.onepagebook.com.onlyonesms.api.body;

public class ShortCardResult {
    public String result;
    public String card_short_url;
    public String card_title;

    public ShortCardResult(String result, String card_short_url , String card_title) {
        this.result = result;
        this.card_short_url = card_short_url;
        this.card_title = card_title;
    }
}
