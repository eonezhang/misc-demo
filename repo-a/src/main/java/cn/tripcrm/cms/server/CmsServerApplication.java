package cn.tripcrm.cms.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CmsServerApplication {

	public static void main(String[] args) {
		SpringApplication.run(CmsServerApplication.class, args);
	}

}
