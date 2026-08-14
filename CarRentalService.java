import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Service Layer performing inventory management, functional stream queries,
 * rental transactions, and financial analytics.
 */
public class CarRentalService {
    private final List<Car> cars = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final List<Rental> rentals = new ArrayList<>();

    private final AtomicInteger carIdGenerator = new AtomicInteger(100);
    private final AtomicInteger customerIdGenerator = new AtomicInteger(500);
    private final AtomicInteger rentalIdGenerator = new AtomicInteger(1000);

    // Fleet Management
    public Car addCar(String brand, String model, CarCategory category, double basePricePerDay) {
        int id = carIdGenerator.incrementAndGet();
        Car car = new Car(id, brand, model, category, basePricePerDay);
        cars.add(car);
        return car;
    }

    public boolean removeCar(int carId) {
        Optional<Car> carOpt = findCarById(carId);
        if (carOpt.isPresent() && carOpt.get().isAvailable()) {
            return cars.remove(carOpt.get());
        }
        return false;
    }

    public List<Car> getAllCars() { return Collections.unmodifiableList(cars); }

    public Optional<Car> findCarById(int carId) {
        return cars.stream().filter(c -> c.getCarId() == carId).findFirst();
    }

    public List<Car> getAvailableCars() {
        return cars.stream().filter(Car::isAvailable).collect(Collectors.toList());
    }

    public List<Car> searchCarsByBrand(String brand) {
        if (brand == null || brand.isBlank()) return getAvailableCars();
        return cars.stream()
                .filter(c -> c.getBrand().equalsIgnoreCase(brand.trim()) ||
                        c.getBrand().toLowerCase().contains(brand.trim().toLowerCase()))
                .collect(Collectors.toList());
    }

    public List<Car> filterCarsByCategory(CarCategory category) {
        return cars.stream().filter(c -> c.getCategory() == category).collect(Collectors.toList());
    }

    public List<Car> getCarsSortedByPrice(boolean ascending) {
        Comparator<Car> comp = Comparator.comparingDouble(Car::getEffectiveDailyRate);
        if (!ascending) comp = comp.reversed();
        return cars.stream().sorted(comp).collect(Collectors.toList());
    }

    public List<Car> filterCarsByMaxPrice(double maxDailyPrice) {
        return cars.stream()
                .filter(c -> c.getEffectiveDailyRate() <= maxDailyPrice)
                .sorted(Comparator.comparingDouble(Car::getEffectiveDailyRate))
                .collect(Collectors.toList());
    }

    // Customer Management
    public Customer registerCustomer(String name, String phoneNumber, String email) {
        int id = customerIdGenerator.incrementAndGet();
        Customer customer = new Customer(id, name, phoneNumber, email);
        customers.add(customer);
        return customer;
    }

    public Optional<Customer> findCustomerById(int customerId) {
        return customers.stream().filter(c -> c.getCustomerId() == customerId).findFirst();
    }

    public List<Customer> getAllCustomers() { return Collections.unmodifiableList(customers); }

    // Rental Operations
    public Optional<Rental> createRental(int customerId, int carId, int days) {
        Optional<Customer> customerOpt = findCustomerById(customerId);
        Optional<Car> carOpt = findCarById(carId);

        if (customerOpt.isEmpty() || carOpt.isEmpty() || !carOpt.get().isAvailable()) {
            return Optional.empty();
        }

        int rentalId = rentalIdGenerator.incrementAndGet();
        Rental rental = new Rental(rentalId, carOpt.get(), customerOpt.get(), days);
        rentals.add(rental);
        return Optional.of(rental);
    }

    public Optional<Rental> returnCar(int rentalId) {
        Optional<Rental> rentalOpt = findRentalById(rentalId);
        if (rentalOpt.isPresent() && !rentalOpt.get().isCompleted()) {
            Rental rental = rentalOpt.get();
            rental.completeRental();
            return Optional.of(rental);
        }
        return Optional.empty();
    }

    public Optional<Rental> findRentalById(int rentalId) {
        return rentals.stream().filter(r -> r.getRentalId() == rentalId).findFirst();
    }

    public List<Rental> getActiveRentals() {
        return rentals.stream().filter(r -> !r.isCompleted()).collect(Collectors.toList());
    }

    public List<Rental> getRentalHistory() { return Collections.unmodifiableList(rentals); }

    public List<Rental> getCustomerRentalHistory(int customerId) {
        return rentals.stream()
                .filter(r -> r.getCustomer().getCustomerId() == customerId)
                .collect(Collectors.toList());
    }

    // Functional Analytics & Financial Dashboard
    public double calculateCompletedRevenue() {
        return rentals.stream().filter(Rental::isCompleted).mapToDouble(Rental::getTotalCost).sum();
    }

    public double calculateTotalPipelineRevenue() {
        return rentals.stream().mapToDouble(Rental::getTotalCost).sum();
    }

    public double getFleetUtilizationRate() {
        if (cars.isEmpty()) return 0.0;
        long rentedCount = cars.stream().filter(c -> !c.isAvailable()).count();
        return ((double) rentedCount / cars.size()) * 100.0;
    }

    public Optional<CarCategory> getMostPopularCategory() {
        return rentals.stream()
                .map(r -> r.getRentedCar().getCategory())
                .collect(Collectors.groupingBy(c -> c, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }

    public double getAverageRentalDuration() {
        return rentals.stream().mapToInt(Rental::getRentalDays).average().orElse(0.0);
    }

    public Map<CarCategory, Long> getCarCountByCategory() {
        return cars.stream().collect(Collectors.groupingBy(Car::getCategory, Collectors.counting()));
    }
}
