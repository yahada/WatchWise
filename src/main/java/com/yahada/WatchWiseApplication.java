package com.yahada;

import com.yahada.net.client.WatchWiseClient;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
class WatchWiseApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(WatchWiseApplication.class, args);
		WatchWiseClient client = context.getBean("watchWiseClient", WatchWiseClient.class);
		System.out.println(client.getSearchResponse("om", 1));
	}
}
