import com.tomanusd.rate.RateFetcher;
import com.tomanusd.rate.Num;
public class ParseTest {
    static int fails = 0;
    static void check(String name, String page, double expect) {
        double r = RateFetcher.parse(page);
        boolean ok = Math.abs(r - expect) <= Math.max(1, expect * 0.002);
        if (!ok) fails++;
        System.out.println((ok ? "PASS " : "FAIL ") + name + " -> " + r + " (expected " + expect + ")");
    }
    public static void main(String[] a) {
        check("persian digits direct quote",
            "<html><h1>تبدیل تومان به دلار</h1><p>۲۹,۳۴۰,۰۰۰ تومان معادل ۱۰۹٫۷۲ دلار آمریکا است</p>"
            + "<table><tr><td>۱ دلار</td><td>۲۶۷,۴۰۰ تومان</td></tr>"
            + "<tr><td>۱۰ دلار</td><td>۲,۶۷۴,۰۰۰ تومان</td></tr></table><script>var x='5 تومان 1 دلار';</script></html>",
            267400);
        check("only big conversion",
            "<div class='result'><span>29,340,000</span> <span>تومان</span> = <b>109.72</b> <span>دلار</span></div>",
            29340000 / 109.72);
        check("english text", "1 USD = 267,400 Toman. 100 USD = 26,740,000 Toman", 267400);
        check("table toman->usd",
            "100,000 تومان 0.37 دلار 1,000,000 تومان 3.74 دلار 10,000,000 تومان 37.40 دلار 50,000,000 تومان 186.99 دلار",
            50000000 / 186.99);
        check("noise ignored",
            "قیمت تتر 270,100 تومان | 1 دلار = 267,400 تومان | 10 دلار = 2,674,000 تومان | کارمزد 5 دلار", 267400);
        check("nothing", "<html>hello world</html>", 0);
        System.out.println("group: " + Num.groupTyping("۱۲۳۴۵۶۷", 0) + " | " + Num.groupTyping("1234.567", 2) + " | " + Num.groupTyping("0012.", 2));
        System.exit(fails == 0 ? 0 : 1);
    }
}
