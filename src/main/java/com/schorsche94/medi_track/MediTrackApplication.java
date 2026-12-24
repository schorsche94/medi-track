package com.schorsche94.medi_track;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.schorsche94.medi_track.kafka.MedicationEventConsumer;
import com.schorsche94.medi_track.telegram_bot.UpdateConsumer;

@SpringBootApplication
@ComponentScan(basePackages = "com.schorsche94.medi_track", excludeFilters = {
		@ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.schorsche94\\.medi_track\\.telegram_bot\\..*"),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = MedicationEventConsumer.class),
		@ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = UpdateConsumer.class)
})
@EnableScheduling
public class MediTrackApplication {

	public static void main(String[] args) {
		SpringApplication.run(MediTrackApplication.class, args);
	}

}
