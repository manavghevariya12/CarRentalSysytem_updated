import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

// ==================== 1. CAR CATEGORY ENUM ====================
enum CarCategory {
    ECONOMY("Economy", 1.0, "Fuel-efficient compact cars suitable for daily commuting."),
    SEDAN("Sedan", 1.25, "Comfortable mid-size sedans ideal for family trips."),
    SUV("SUV", 1.60, "Spacious sport utility vehicles with high capacity."),
    LUXURY("Luxury", 2.50, "Premium luxury vehicles offering peak comfort and performance."),
    SPORTS("Sports", 3.00, "High-performance sports cars for driving enthusiasts.");

    private final String displayName;
    private final double rateMultiplier;
    private final String description;

    CarCategory(String displayName, double rateMultiplier, String description) {
        this.displayName = displayName;
        this.rateMultiplier = rateMultiplier;
        this.description = description;
    }

    public String getDisplayName() { return displayName; }
    public double getRateMultiplier() { return rateMultiplier; }
    public String getDescription() { return description; }

    @Override
    public String toString() { return displayName; }
}

// ==================== 2. CAR MODEL ====================
public class Car {
    private final int carId;
    private String brand;
    private String model;
    private CarCategory category;
    private double basePricePerDay;
    private boolean isAvailable;

    public Car(int carId, String brand, String model, CarCategory category, double basePricePerDay) {
        this.carId = carId;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.basePricePerDay = basePricePerDay;
        this.isAvailable = true;
    }

    public int getCarId() { return carId; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public CarCategory getCategory() { return category; }
    public void setCategory(CarCategory category) { this.category = category; }
    public double getBasePricePerDay() { return basePricePerDay; }
    public void setBasePricePerDay(double basePricePerDay) { this.basePricePerDay = basePricePerDay; }
    public boolean isAvailable() { return isAvailable; }
    public void setAvailable(boolean available) { isAvailable = available; }

    public double calculateRentalCost(int rentalDays) {
        if (rentalDays <= 0) {
            throw new IllegalArgumentException("Rental duration must be at least 1 day.");
        }
        return basePricePerDay * category.getRateMultiplier() * rentalDays;
    }

    public double getEffectiveDailyRate() {
        return basePricePerDay * category.getRateMultiplier();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Car car = (Car) o;
        return carId == car.carId;
    }

    @Override
    public int hashCode() { return Objects.hash(carId); }

    @Override
    public String toString() {
        return String.format("ID: %-3d | %-12s %-12s | Category: %-8s | Rate: $%.2f/day | Status: %s",
                carId, brand, model, category.getDisplayName(), getEffectiveDailyRate(),
                isAvailable ? "AVAILABLE" : "RENTED");
    }
}

// ==================== 3. CUSTOMER MODEL ====================
class Customer {
    private final int customerId;
    private String name;
    private String phoneNumber;
    private String email;
    private int rentalCount;

    public Customer(int customerId, String name, String phoneNumber, String email) {
        this.customerId = customerId;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.rentalCount = 0;
    }

    public int getCustomerId() { return customerId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public int getRentalCount() { return rentalCount; }
    public void incrementRentalCount() { this.rentalCount++; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Customer customer = (Customer) o;
        return customerId == customer.customerId;
    }

    @Override
    public int hashCode() { return Objects.hash(customerId); }

    @Override
    public String toString() {
        return String.format("ID: %-3d | Name: %-18s | Phone: %-12s | Email: %-22s | Total Rentals: %d",
                customerId, name, phoneNumber, email, rentalCount);
    }
}

// ==================== 4. RENTAL TRANSACTION MODEL ====================
class Rental {
    private final int rentalId;
    private final Car rentedCar;
    private final Customer customer;
    private final int rentalDays;
    private final LocalDateTime rentalDate;
    private final double totalCost;
    private boolean isCompleted;

    public Rental(int rentalId, Car rentedCar, Customer customer, int rentalDays) {
        if (!rentedCar.isAvailable()) {
            throw new IllegalStateException("Car is not available for rental.");
        }
        this.rentalId = rentalId;
        this.rentedCar = rentedCar;
        this.customer = customer;
        this.rentalDays = rentalDays;
        this.rentalDate = LocalDateTime.now();
        this.totalCost = rentedCar.calculateRentalCost(rentalDays);
        this.isCompleted = false;

        this.rentedCar.setAvailable(false);
        this.customer.incrementRentalCount();
    }

    public int getRentalId() { return rentalId; }
    public Car getRentedCar() { return rentedCar; }
    public Customer getCustomer() { return customer; }
    public int getRentalDays() { return rentalDays; }
    public LocalDateTime getRentalDate() { return rentalDate; }
    public double getTotalCost() { return totalCost; }
    public boolean isCompleted() { return isCompleted; }

    public void completeRental() {
        if (isCompleted) {
            throw new IllegalStateException("Rental is already completed.");
        }
        this.isCompleted = true;
        this.rentedCar.setAvailable(true);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Rental rental = (Rental) o;
        return rentalId == rental.rentalId;
    }

    @Override
    public int hashCode() { return Objects.hash(rentalId); }

    @Override
    public String toString() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        return String.format("Rental #%-3d | Date: %s | Customer: %-15s | Car: %-12s %-12s | Days: %-2d | Total: $%.2f | Status: %s",
                rentalId, rentalDate.format(formatter), customer.getName(), rentedCar.getBrand(), rentedCar.getModel(),
                rentalDays, totalCost, isCompleted ? "COMPLETED" : "ACTIVE");
    }
}
