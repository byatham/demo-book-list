package com.sd.tech;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.EnableScheduling;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;

@SpringBootApplication
@EnableScheduling
public class DemoBooksListApplication {
	@Autowired
	private Environment environment;

	public static void main(String[] args) {

		System.out.println(java.time.ZoneId.systemDefault());

		SpringApplication.run(DemoBooksListApplication.class, args);

	}

	@PostConstruct
	public void displayApplicationUrls() {

		String port = environment.getProperty("local.server.port", environment.getProperty("server.port", "8080"));

		System.out.println("URL info: http://localhost:" + port + "/actuator/health");

		System.out.println("Swagger endpoint: http://localhost:" + port + "/swagger-ui/index.html");

		String addbook = """
								curl -X 'POST' \
				  'http://localhost:8082/book' \
				  -H 'accept: */*' \
				  -H 'Content-Type: application/json' \
				  -d '{
				  "id": 1,
				  "name": "AWS",
				  "authorName": "Balu"
				}'

							""";
		System.out.println("add book : " + addbook);
	}

	@Bean
	MeterRegistryCustomizer<MeterRegistry> metricsCommonTags() {
		return registry -> registry.config().commonTags("application", "demo-book-list");
	}

}
