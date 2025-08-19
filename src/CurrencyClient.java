import org.apache.xmlrpc.XmlRpcClient;
import java.util.Scanner;
import java.util.Vector;

public class CurrencyClient
{
    public static void main(String[] args)
    {
        try
        {
            XmlRpcClient client = new XmlRpcClient("http://localhost:8080");

            Scanner sc = new Scanner(System.in);
            System.out.print("Введіть код валюти (USD, EUR, GBP): ");
            String currency = sc.nextLine().trim();

            Vector<Object> params = new Vector<>();
            params.add(currency);

            Object result = client.execute("currency.getRate", params);

            double rate = ((Number) result).doubleValue();

            if (rate < 0)
            {
                System.out.println("Валюта не знайдена!");
            } else
            {
                System.out.println("Курс " + currency.toUpperCase() + " = " + rate + " грн");
            }
        }
        catch (Exception e)
        {
            System.err.println("Помилка клієнта: " + e.getMessage());
        }

    }
}