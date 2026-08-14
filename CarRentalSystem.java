import java.util.*;

// ==================== CONSOLE INTERFACE ====================
class ConsoleUI {
    private final CarRentalService service;
    private final Scanner scanner;

    public ConsoleUI(CarRentalService service) {
        this.service = service;
        this.scanner = new Scanner(System.in);
    }

    public void start() {
        printBanner();
        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Select an option (1-7): ", 1, 7);
            System.out.println();
            switch (choice) {
                case 1 -> viewFleetMenu();
                case 2 -> rentCarMenu();
                case 3 -> returnCarMenu();
                case 4 -> customerMenu();
                case 5 -> inventoryManagementMenu();
                case 6 -> analyticsDashboard();
                case 7 -> {
                    printExitMessage();
                    running = false;
                }
            }
        }
    }

    private void printBanner() {
        System.out.println("==========================================================================");
        System.out.println("   ______    _     _____    _____  ______ _   _ _______  ___  _          ");
        System.out.println("  / ____/   / \\   |  __ \\  |  __ \\|  ____| \\ | |__   __|/ _ \\| |         ");
        System.out.println(" | |       / _ \\  | |__) | | |__) | |__  |  \\| |  | |  / /_\\ \\ |         ");
        System.out.println(" | |      / ___ \\ |  _  /  |  _  /|  __| | . ` |  | |  |  _  | |         ");
        System.out.println(" | |____ / /   \\ \\| | \\ \\  | | \\ \\| |____| |\\  |  | |  | | | | |____     ");
        System.out.println("  \\_____/_/     \\_\\_|  \\_\\ |_|  \\_\\______|_| \\_|  |_|  |_| |_|______|    ");
        System.out.println("                        SYSTEM v2.0 (MODERN JAVA)                         ");
        System.out.println("==========================================================================");
    }

    private void printMainMenu() {
        System.out.println("\n----------------------------- MAIN MENU ----------------------------------");
        System.out.println("  1. View Fleet & Search Inventory");
        System.out.println("  2. Rent a Car");
        System.out.println("  3. Return a Rented Car");
        System.out.println("  4. Customer Directory & Registration");
        System.out.println("  5. Fleet Inventory Management (Add / Remove)");
        System.out.println("  6. Business Analytics & Financial Dashboard");
        System.out.println("  7. Exit System");
        System.out.println("--------------------------------------------------------------------------");
    }

    private void viewFleetMenu() {
        System.out.println("=== FLEET INVENTORY MENU ===");
        System.out.println("1. View All Cars");
        System.out.println("2. View Available Cars Only");
        System.out.println("3. Search Cars by Brand");
        System.out.println("4. Filter Cars by Category");
        System.out.println("5. Filter Cars by Max Price");
        System.out.println("6. View Cars Sorted by Price");
        int subChoice = readInt("Enter choice (1-6): ", 1, 6);

        switch (subChoice) {
            case 1 -> displayCarList("ALL CARS IN FLEET", service.getAllCars());
            case 2 -> displayCarList("AVAILABLE CARS", service.getAvailableCars());
            case 3 -> {
                String brand = readString("Enter Brand Name to search: ");
                displayCarList("SEARCH RESULTS FOR: " + brand, service.searchCarsByBrand(brand));
            }
            case 4 -> {
                CarCategory cat = selectCategory();
                displayCarList("CATEGORY: " + cat.getDisplayName(), service.filterCarsByCategory(cat));
            }
            case 5 -> {
                double maxPrice = readDouble("Enter maximum daily rate ($): ", 1.0, 10000.0);
                displayCarList("CARS UNDER $" + maxPrice + "/day", service.filterCarsByMaxPrice(maxPrice));
            }
            case 6 -> {
                int sortOrder = readInt("Sort Order: 1 for Low-to-High, 2 for High-to-Low: ", 1, 2);
                displayCarList("CARS SORTED BY PRICE", service.getCarsSortedByPrice(sortOrder == 1));
            }
        }
    }

    private void displayCarList(String title, List<Car> cars) {
        System.out.println("\n=========================================================================================");
        System.out.println("  " + title);
        System.out.println("=========================================================================================");
        if (cars.isEmpty()) {
            System.out.println("  No cars match the specified criteria.");
        } else {
            cars.forEach(car -> System.out.println("  " + car));
        }
        System.out.println("=========================================================================================\n");
    }

    private void rentCarMenu() {
        System.out.println("=== RENT A CAR ===");
        List<Car> availableCars = service.getAvailableCars();
        if (availableCars.isEmpty()) {
            System.out.println("Sorry, there are currently no available cars in the fleet.");
            return;
        }

        List<Customer> customers = service.getAllCustomers();
        System.out.println("\nRegistered Customers:");
        customers.forEach(c -> System.out.println("  " + c));
        
        int customerId = readInt("\nEnter Customer ID (or 0 to register new customer): ", 0, 999999);
        if (customerId == 0) {
            Customer newCustomer = registerNewCustomerPrompt();
            customerId = newCustomer.getCustomerId();
        } else {
            Optional<Customer> custOpt = service.findCustomerById(customerId);
            if (custOpt.isEmpty()) {
                System.out.println("Error: Customer ID not found. Please register first.");
                return;
            }
        }

        displayCarList("AVAILABLE CARS FOR RENT", availableCars);
        int carId = readInt("Enter Car ID to rent: ", 1, 99999);
        
        Optional<Car> carOpt = service.findCarById(carId);
        if (carOpt.isEmpty() || !carOpt.get().isAvailable()) {
            System.out.println("Error: Selected car ID is invalid or unavailable.");
            return;
        }

        Car car = carOpt.get();
        int days = readInt("Enter Rental Duration (days): ", 1, 365);

        double totalCost = car.calculateRentalCost(days);
        System.out.println("\n------------------- RENTAL SUMMARY -------------------");
        System.out.printf("  Car Model:       %s %s (%s)\n", car.getBrand(), car.getModel(), car.getCategory().getDisplayName());
        System.out.printf("  Daily Rate:      $%.2f/day\n", car.getEffectiveDailyRate());
        System.out.printf("  Rental Days:     %d days\n", days);
        System.out.printf("  TOTAL PRICE:     $%.2f\n", totalCost);
        System.out.println("-----------------------------------------------------");

        String confirm = readString("Confirm Rental (Y/N)? ");
        if (confirm.equalsIgnoreCase("Y")) {
            Optional<Rental> rentalOpt = service.createRental(customerId, carId, days);
            if (rentalOpt.isPresent()) {
                System.out.println("\n SUCCESS! Rental created successfully.");
                System.out.println("Receipt Details:\n  " + rentalOpt.get());
            } else {
                System.out.println("Failed to create rental.");
            }
        } else {
            System.out.println("Rental transaction cancelled.");
        }
    }

    private void returnCarMenu() {
        System.out.println("=== RETURN A RENTED CAR ===");
        List<Rental> activeRentals = service.getActiveRentals();
        if (activeRentals.isEmpty()) {
            System.out.println("There are no active rentals to return.");
            return;
        }

        System.out.println("\nActive Rentals:");
        activeRentals.forEach(r -> System.out.println("  " + r));

        int rentalId = readInt("\nEnter Rental ID to return: ", 1, 999999);
        Optional<Rental> rentalOpt = service.returnCar(rentalId);

        if (rentalOpt.isPresent()) {
            Rental rental = rentalOpt.get();
            System.out.println("\n SUCCESS! Car returned successfully.");
            System.out.printf("Car %s %s is now back in available fleet.\n",
                    rental.getRentedCar().getBrand(), rental.getRentedCar().getModel());
            System.out.printf("Total Amount Settled: $%.2f\n", rental.getTotalCost());
        } else {
            System.out.println("Error: Invalid Rental ID or rental was already completed.");
        }
    }

    private void customerMenu() {
        System.out.println("=== CUSTOMER DIRECTORY MENU ===");
        System.out.println("1. View All Registered Customers");
        System.out.println("2. Register New Customer");
        System.out.println("3. View Customer Rental History");
        int subChoice = readInt("Enter choice (1-3): ", 1, 3);

        switch (subChoice) {
            case 1 -> {
                System.out.println("\nRegistered Customers:");
                service.getAllCustomers().forEach(c -> System.out.println("  " + c));
            }
            case 2 -> registerNewCustomerPrompt();
            case 3 -> {
                int customerId = readInt("Enter Customer ID: ", 1, 999999);
                List<Rental> history = service.getCustomerRentalHistory(customerId);
                if (history.isEmpty()) {
                    System.out.println("No rental history found for customer ID: " + customerId);
                } else {
                    System.out.println("\nRental History for Customer ID " + customerId + ":");
                    history.forEach(r -> System.out.println("  " + r));
                }
            }
        }
    }

    private Customer registerNewCustomerPrompt() {
        System.out.println("\n--- New Customer Registration ---");
        String name = readString("Enter Full Name: ");
        String phone = readString("Enter Phone Number: ");
        String email = readString("Enter Email Address: ");
        Customer customer = service.registerCustomer(name, phone, email);
        System.out.println(" Customer registered successfully! Assigned ID: " + customer.getCustomerId());
        return customer;
    }

    private void inventoryManagementMenu() {
        System.out.println("=== FLEET INVENTORY MANAGEMENT ===");
        System.out.println("1. Add New Car to Fleet");
        System.out.println("2. Remove Car from Fleet");
        int choice = readInt("Enter choice (1-2): ", 1, 2);

        if (choice == 1) {
            System.out.println("\n--- Add New Car ---");
            String brand = readString("Enter Car Brand (e.g. BMW): ");
            String model = readString("Enter Car Model (e.g. M3): ");
            CarCategory category = selectCategory();
            double basePrice = readDouble("Enter Base Price per day ($): ", 10.0, 5000.0);

            Car car = service.addCar(brand, model, category, basePrice);
            System.out.println(" Car added to fleet successfully!\n Details: " + car);
        } else {
            int carId = readInt("Enter Car ID to remove: ", 1, 99999);
            boolean removed = service.removeCar(carId);
            if (removed) {
                System.out.println(" Car ID " + carId + " removed from fleet inventory.");
            } else {
                System.out.println(" Could not remove car. Either ID does not exist or car is currently rented out.");
            }
        }
    }

    private void analyticsDashboard() {
        System.out.println("==========================================================================");
        System.out.println("                BUSINESS ANALYTICS & FINANCIAL DASHBOARD                  ");
        System.out.println("==========================================================================");
        System.out.printf("  Total Fleet Size:            %d vehicles\n", service.getAllCars().size());
        System.out.printf("  Cars Available:              %d vehicles\n", service.getAvailableCars().size());
        System.out.printf("  Active Rentals:              %d vehicles\n", service.getActiveRentals().size());
        System.out.printf("  Fleet Utilization Rate:      %.1f%%\n", service.getFleetUtilizationRate());
        System.out.println("  ----------------------------------------------------------------------");
        System.out.printf("  Settled Revenue (Completed): $%.2f\n", service.calculateCompletedRevenue());
        System.out.printf("  Total Revenue (With Active): $%.2f\n", service.calculateTotalPipelineRevenue());
        System.out.printf("  Average Rental Duration:     %.1f days\n", service.getAverageRentalDuration());
        
        Optional<CarCategory> popCat = service.getMostPopularCategory();
        System.out.printf("  Most Popular Category:       %s\n", popCat.map(CarCategory::getDisplayName).orElse("N/A"));

        System.out.println("  ----------------------------------------------------------------------");
        System.out.println("  Fleet Breakdown by Category:");
        service.getCarCountByCategory().forEach((cat, count) ->
                System.out.printf("    - %-10s: %d vehicle(s)\n", cat.getDisplayName(), count));
        System.out.println("==========================================================================\n");
    }

    private void printExitMessage() {
        System.out.println("==========================================================================");
        System.out.println("   Thank you for using CAR RENTAL SYSTEM! Have a wonderful day!        ");
        System.out.println("==========================================================================");
    }

    private CarCategory selectCategory() {
        System.out.println("Select Category:");
        CarCategory[] categories = CarCategory.values();
        for (int i = 0; i < categories.length; i++) {
            System.out.printf("  %d. %-8s (Multiplier: %.2fx) - %s\n",
                    i + 1, categories[i].getDisplayName(), categories[i].getRateMultiplier(), categories[i].getDescription());
        }
        int catIndex = readInt("Select category (1-" + categories.length + "): ", 1, categories.length);
        return categories[catIndex - 1];
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                String input = scanner.nextLine().trim();
                int val = Integer.parseInt(input);
                if (val >= min && val <= max) return val;
                System.out.printf("Invalid input. Enter an integer between %d and %d.\n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid number.");
            }
        }
    }

    private double readDouble(String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            try {
                String input = scanner.nextLine().trim();
                double val = Double.parseDouble(input);
                if (val >= min && val <= max) return val;
                System.out.printf("Invalid input. Enter a value between %.2f and %.2f.\n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a valid decimal number.");
            }
        }
    }

    private String readString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isEmpty()) return input;
            System.out.println("Input cannot be blank. Please try again.");
        }
    }
}

// ==================== MAIN APPLICATION ENTRY POINT ====================
public class CarRentalSystem {
    public static void main(String[] args) {
        CarRentalService service = new CarRentalService();

        // Seed initial fleet inventory
        Car c1 = service.addCar("Toyota", "Corolla", CarCategory.ECONOMY, 40.00);
        Car c2 = service.addCar("Honda", "City", CarCategory.SEDAN, 50.00);
        Car c3 = service.addCar("Ford", "Mustang", CarCategory.SPORTS, 120.00);
        Car c4 = service.addCar("Mercedes", "G-Wagon", CarCategory.LUXURY, 250.00);
        Car c5 = service.addCar("BMW", "X5", CarCategory.SUV, 110.00);
        Car c6 = service.addCar("Tesla", "Model 3", CarCategory.SEDAN, 75.00);
        Car c7 = service.addCar("Porsche", "911 Carrera", CarCategory.SPORTS, 300.00);
        Car c8 = service.addCar("Hyundai", "Tucson", CarCategory.SUV, 65.00);

        // Seed initial customer records
        Customer cust1 = service.registerCustomer("Alice Smith", "555-0101", "alice.smith@example.com");
        Customer cust2 = service.registerCustomer("Bob Jones", "555-0102", "bob.jones@example.com");
        Customer cust3 = service.registerCustomer("Charlie Brown", "555-0103", "charlie.b@example.com");

        // Seed sample transactions
        service.createRental(cust1.getCustomerId(), c1.getCarId(), 3).ifPresent(r -> service.returnCar(r.getRentalId()));
        service.createRental(cust2.getCustomerId(), c5.getCarId(), 5);

        // Launch UI
        ConsoleUI ui = new ConsoleUI(service);
        ui.start();
    }
}
