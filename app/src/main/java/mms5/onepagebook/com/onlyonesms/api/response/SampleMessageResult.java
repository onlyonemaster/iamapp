package mms5.onepagebook.com.onlyonesms.api.response;


public class SampleMessageResult {

    public String count;
    public String update;
    public items items[];
    public String token_res;

    public SampleMessageResult(String count, String update, items[] items , String token_res){
        this.count = count;
        this.update = update;
        this.items = items;
        this.token_res = token_res;
    }

    public static class items {
        public String title;
        public String content;
        public String image;
        public String type;
        public String service_state;
        public String idx;

        public items(String title, String content, String image, String type , String service_state , String idx) {
            this.title = title;
            this.content = content;
            this.image = image;
            this.type = type;
            this.service_state = service_state;
            this.idx = idx;
        }
    }

}
