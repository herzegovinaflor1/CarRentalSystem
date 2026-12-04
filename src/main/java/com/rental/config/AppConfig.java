package com.rental.config;

import com.rental.domain.Car;
import com.rental.domain.CarPromotion;
import com.rental.domain.CarType;
import com.rental.repository.CarPromotionRepository;
import com.rental.repository.CarRepository;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

@Configuration
public class AppConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public OpenAPI carRentalOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Car Rental System API")
                        .description("RESTful API for reserving Sedan, SUV, and Van vehicles with concurrency-safe capacity checks.")
                        .version("1.0.0"));
    }

    @Bean
    public CommandLineRunner seedFleet(CarRepository carRepository, CarPromotionRepository carPromotionRepository) {
        return args -> {
            if (carRepository.count() == 0) {
                List<Car> cars = carRepository.saveAll(List.of(
                        sedan("SEDAN-01", "Toyota Camry", "50.00"),
                        sedan("SEDAN-02", "Honda Accord", "48.00"),
                        sedan("SEDAN-03", "Skoda Octavia", "45.00"),
                        suv("SUV-01", "Toyota RAV4", "70.00"),
                        suv("SUV-02", "Volvo XC60", "85.00"),
                        van("VAN-01", "Mercedes-Benz Vito", "95.00")
                ));

                carPromotionRepository.saveAll(List.of(
                        new CarPromotion(
                                findByModel(cars, "Toyota Camry"),
                                "Booking.com",
                                "Book this car together with a hotel stay on Booking.com to save 15% on your rental",
                                new BigDecimal("15")
                        ),
                        new CarPromotion(
                                findByModel(cars, "Volvo XC60"),
                                "Expedia",
                                "Bundle this SUV with an Expedia hotel package to save 10% on your rental",
                                new BigDecimal("10")
                        )
                ));
            }
        };
    }

    private Car findByModel(List<Car> cars, String model) {
        return cars.stream()
                .filter(car -> car.getModel().equals(model))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Seed car not found: " + model));
    }

    private Car sedan(String id, String model, String dailyRate) {
        Car car = new Car(id, CarType.SEDAN, model, new BigDecimal(dailyRate));
        car.addCharacteristic("seats", "5");
        car.addCharacteristic("transmission", "automatic");
        car.addCharacteristic("fuel_type", "petrol");
        addCommonAdditionals(car);
        return car;
    }

    private Car suv(String id, String model, String dailyRate) {
        Car car = new Car(id, CarType.SUV, model, new BigDecimal(dailyRate));
        car.addCharacteristic("seats", "7");
        car.addCharacteristic("transmission", "automatic");
        car.addCharacteristic("fuel_type", "diesel");
        car.addCharacteristic("drive_type", "4WD");
        addCommonAdditionals(car);
        return car;
    }

    private Car van(String id, String model, String dailyRate) {
        Car car = new Car(id, CarType.VAN, model, new BigDecimal(dailyRate));
        car.addCharacteristic("seats", "9");
        car.addCharacteristic("transmission", "manual");
        car.addCharacteristic("fuel_type", "diesel");
        addCommonAdditionals(car);
        return car;
    }

    private void addCommonAdditionals(Car car) {
        car.addAdditional("kids_seat", "Kids seat", new BigDecimal("15.00"));
        car.addAdditional("gps", "GPS navigation", new BigDecimal("10.00"));
        car.addAdditional("additional_driver", "Additional driver", new BigDecimal("20.00"));
    }
}
