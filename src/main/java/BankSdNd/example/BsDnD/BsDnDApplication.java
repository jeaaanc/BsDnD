package BankSdNd.example.BsDnD;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BsDnDApplication {

	public static void main(String[] args) {
		Dotenv dotenv = Dotenv.configure()
				.directory("./bsdnd")
				.ignoreIfMissing()
				.load();

		if (dotenv.get("DB_NAME") == null) {
			dotenv = Dotenv.configure()
					.ignoreIfMissing()
					.load();
		}
		
		setSystemProperty(dotenv, "DB_NAME");
		setSystemProperty(dotenv, "DB_USER");
		setSystemProperty(dotenv, "DB_PASSWORD");
		setSystemProperty(dotenv, "JWT_SECRET");

		SpringApplication.run(BsDnDApplication.class, args);
	}

	private static void setSystemProperty(Dotenv dotenv, String key) {
		String value = dotenv.get(key);
		if (value != null) {
			System.setProperty(key, value);
		}
	}
}
