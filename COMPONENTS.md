# 🧩 System Components & Architecture Guide

This document provides a comprehensive component breakdown and architectural reference for the **Car Rental System**. It details the structural design, data entities, service engine, presentation layer, data flows, and design patterns implemented across the codebase.

---

## 1. High-Level System Architecture

The application follows a **3-Tier Layered Architecture** ensuring clear separation of concerns between user interaction, business rules, and domain state management.

```mermaid
graph TD
    UI[Presentation Layer<br/>CarRentalSystem.java / ConsoleUI] -->|Invokes Service Methods| Service[Business & Service Layer<br/>CarRentalService.java]
    Service -->|Manages & Queries| Domain[Domain Entities Layer<br/>Car.java]
    
    subgraph Domain Models
        CarCategory[CarCategory Enum]
        Car[Car Entity]
        Customer[Customer Entity]
        Rental[Rental Entity]
    end

    Domain --- CarCategory
    Domain --- Car
    Domain --- Customer
    Domain --- Rental
```

### Layer Breakdown

| Architectural Layer | File | Responsibilities |
| :--- | :--- | :--- |
| **Presentation Layer** | [CarRentalSystem.java](file:///c:/Users/Manav/Desktop/Car%20Rental%20System/CarRentalSystem.java) | Renders ASCII user interface, processes console inputs safely, routes menu choices, formats output tables. |
| **Business Logic Layer** | [CarRentalService.java](file:///c:/Users/Manav/Desktop/Car%20Rental%20System/CarRentalService.java) | Executes fleet search, processes rental & return transactions, generates thread-safe IDs, calculates business analytics. |
| **Domain Entities Layer** | [Car.java](file:///c:/Users/Manav/Desktop/Car%20Rental%20System/Car.java) | Holds domain models (`CarCategory`, `Car`, `Customer`, `Rental`), implements state guards, and calculates itemized rates. |

---

## 2. Component Specifications

### A. Domain Entities (`Car.java`)

#### 1. `CarCategory` (Enum)
* **Purpose**: Represents vehicle categories with associated pricing strategies and metadata.
* **Fields**:
  * `displayName` (`String`): Human-readable name (e.g., "Economy", "Luxury").
  * `rateMultiplier` (`double`): Pricing multiplier (1.0x for Economy up to 3.0x for Sports).
  * `description` (`String`): Category summary for UI display.
* **Key Functionality**: Provides multiplier lookup via `getRateMultiplier()` used in rental cost calculations.

#### 2. `Car` (Model Class)
* **Purpose**: Represents individual fleet vehicles.
* **Fields**:
  * `carId` (`int`): Unique identifier.
  * `brand` (`String`), `model` (`String`): Vehicle specs.
  * `category` (`CarCategory`): Link to pricing multiplier.
  * `basePricePerDay` (`double`): Unadjusted daily base rate.
  * `isAvailable` (`boolean`): Availability status flag.
* **Key Methods**:
  * `getEffectiveDailyRate()`: Calculates daily rate (`basePricePerDay * category.getRateMultiplier()`).
  * `calculateRentalCost(int rentalDays)`: Returns total rental cost with validation (`rentalDays > 0`).

#### 3. `Customer` (Model Class)
* **Purpose**: Represents registered customers and tracks rental engagement.
* **Fields**:
  * `customerId` (`int`): Unique customer ID.
  * `name`, `phoneNumber`, `email` (`String`): Contact information.
  * `rentalCount` (`int`): Cumulative rentals count.
* **Key Methods**:
  * `incrementRentalCount()`: Thread-safe state update incrementing activity metric upon rental creation.

#### 4. `Rental` (Transaction Model Class)
* **Purpose**: Encapsulates active or historical rental agreements between a customer and a car.
* **Fields**:
  * `rentalId` (`int`): Unique transaction ID.
  * `rentedCar` (`Car`), `customer` (`Customer`): Domain entity references.
  * `rentalDays` (`int`), `rentalDate` (`LocalDateTime`): Duration & start timestamp.
  * `totalCost` (`double`): Calculated cost fixed at transaction time.
  * `isCompleted` (`boolean`): Settlement flag.
* **State Safety Guards**:
  * Constructor validates `rentedCar.isAvailable()`, marks car unavailable (`setAvailable(false)`), and updates customer rental counter.
  * `completeRental()` checks `!isCompleted`, marks transaction completed, and restores car availability (`setAvailable(true)`).

---

### B. Business & Service Layer (`CarRentalService.java`)

The `CarRentalService` acts as the central business engine managing in-memory collections and processing stream queries.

#### 1. Identity Generators (`AtomicInteger`)
* `carIdGenerator`: Auto-increments from `100`.
* `customerIdGenerator`: Auto-increments from `500`.
* `rentalIdGenerator`: Auto-increments from `1000`.

#### 2. Fleet Management Component
* `addCar(brand, model, category, basePrice)`: Assigns unique ID and registers new vehicle.
* `removeCar(carId)`: Removes vehicle if present and currently available.
* `searchCarsByBrand(brand)`: Performs case-insensitive partial substring searching via Streams.
* `filterCarsByCategory(category)` / `filterCarsByMaxPrice(maxPrice)`: Stream filtering operations.
* `getCarsSortedByPrice(ascending)`: Functional sorting using `Comparator.comparingDouble(Car::getEffectiveDailyRate)`.

#### 3. Transaction Processing Component
* `createRental(customerId, carId, days)`: Atomic creation verifying customer existence, car availability, and duration. Returns `Optional<Rental>`.
* `returnCar(rentalId)`: Finds active rental by ID, executes completion state transition, and returns updated `Optional<Rental>`.

#### 4. Business Analytics & Financial Dashboard
* `calculateCompletedRevenue()`: Sums total costs of all completed transactions (`Rental::isCompleted`).
* `calculateTotalPipelineRevenue()`: Sums revenue across active + completed rentals.
* `getFleetUtilizationRate()`: Calculates live fleet utilization ratio (`(rentedCars / totalCars) * 100.0`).
* `getMostPopularCategory()`: Grouping collector finding the `CarCategory` with maximum rental count.
* `getAverageRentalDuration()`: Averages rental days across historical rentals.

---

### C. Presentation & CLI Layer (`CarRentalSystem.java`)

#### 1. `ConsoleUI` Controller
* Manages menu routing loop (`while (running)`).
* `readInt()` / `readDouble()` / `readString()`: Input helper methods containing validation loops to catch non-numeric entries (`InputMismatchException`) and prevent system crashes.

#### 2. Submenus & Views
* **Fleet View**: All cars, available cars, search by brand, filter category/price, sort by rate.
* **Rental Operations**: Car rental wizard with real-time cost previews and customer verification.
* **Return Workflow**: Settlement process displaying return confirmation receipts.
* **Customer Directory**: Customer listing and registration module.
* **Fleet Management**: Admin panel to expand or decommission vehicles.
* **Financial Dashboard**: Executive breakdown of revenue, utilization percentage, popular categories, and duration metrics.

---

## 3. Component Interaction & Data Flows

### A. Rental Creation Sequence
1. **User Action**: Enters customer ID, car ID, and rental duration in `ConsoleUI`.
2. **Service Request**: `ConsoleUI` calls `CarRentalService.createRental(customerId, carId, days)`.
3. **Lookup & Validation**:
   - `findCustomerById(customerId)` searches customers stream.
   - `findCarById(carId)` searches cars stream and checks `car.isAvailable()`.
4. **Entity Initialization**: If valid, `Rental` constructor executes:
   - Sets `rentedCar.setAvailable(false)`.
   - Calls `customer.incrementRentalCount()`.
5. **Response**: `Rental` record wrapped in `Optional<Rental>` returned to UI for receipt rendering.

```
ConsoleUI -> CarRentalService: createRental(501, 102, 5)
CarRentalService -> Fleet List: findCarById(102)
CarRentalService -> Customer Directory: findCustomerById(501)
CarRentalService -> Rental: new Rental(1001, car, customer, 5)
Rental -> Car: setAvailable(false)
Rental -> Customer: incrementRentalCount()
CarRentalService -> ConsoleUI: Optional.of(rental)
```

---

## 4. Key Design Patterns & Software Engineering Practices

1. **Service Layer Pattern**: Decouples UI logic from state storage and entity management.
2. **Strategy Multiplier Pattern**: Encapsulates pricing rules inside `CarCategory` enum without altering core `Car` class logic.
3. **Defensive Copies**: Collections exposed by `CarRentalService` (`getAllCars()`, `getAllCustomers()`, `getRentalHistory()`) return `Collections.unmodifiableList(...)` preventing external list tampering.
4. **State Encapsulation**: Domain models manage their internal state guards (`isAvailable` flip on rental creation/completion).
5. **Null Safety**: Methods returning potentially missing entities return `Optional<T>` to enforce explicit presence checking.
6. **Thread-Safe Identifiers**: `AtomicInteger` guarantees thread-safe ID increments across operations.

---
