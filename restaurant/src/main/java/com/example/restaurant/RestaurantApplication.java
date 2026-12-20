package com.example.restaurant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// точка входа, отсюда запускается всё приложение
@SpringBootApplication
public class RestaurantApplication {
	public static void main(String[] args) {
		// поднимает spring, встроенный сервер tomcat и подключение к базе
		SpringApplication.run(RestaurantApplication.class, args);
	}
}
