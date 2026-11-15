# Test guide

The six design patterns each have a dedicated test class. Package names mirror the
production code. Device and controller checks have their own supporting classes;
scenarios that verify collaboration between patterns are in `integration`.

There are **45 tests in 9 classes**. The previous 30 test scenarios are preserved.
The former combined null-dependency check is split into Observer, Strategy and
Controller checks. Additional cases cover builder independence, temperature limits,
legacy state delegation, subscription timing and real device command failures.

## Structure

```text
src/test/java/com/smarthome/
├── patterns/
│   ├── adapter/
│   │   └── AdapterTest.java
│   ├── builder/
│   │   └── BuilderTest.java
│   ├── facade/
│   │   ├── FacadeTest.java
│   │   └── control/
│   │       └── SmartHomeControllerTest.java
│   ├── factory/
│   │   ├── FactoryMethodTest.java
│   │   └── device/
│   │       └── SmartDeviceTest.java
│   ├── observer/
│   │   └── ObserverTest.java
│   └── strategy/
│       └── StrategyTest.java
└── integration/
    └── SmartHomeIntegrationTest.java
```

## Responsibilities

| Test class | Tests | Responsibility |
|---|---:|---|
| `FactoryMethodTest` | 3 | Factory Method: light and thermostat creation |
| `BuilderTest` | 8 | Builder: construction, duplicate IDs and independent home configuration |
| `AdapterTest` | 3 | Adapter: legacy power controls and constructor validation |
| `FacadeTest` | 4 | Facade: simplified commands, night mode and argument validation |
| `ObserverTest` | 6 | Observer: subscriptions, delivery failures and nested event processing |
| `StrategyTest` | 4 | Strategy: Home/Away modes, replacement and custom strategies |
| `SmartDeviceTest` | 5 | Supporting devices: identity validation and temperature limits |
| `SmartHomeControllerTest` | 5 | Supporting controller: command validation, events and device failures |
| `SmartHomeIntegrationTest` | 7 | Integration: interactions between patterns and all-six-pattern scenario |

Each test runs with fresh fixtures and does not depend on execution order.
`@DisplayName` labels make the pattern and scenario visible in IntelliJ and Maven.

## Running tests

Run everything from the project root:

```sh
mvn test
```

Run a particular pattern:

```sh
mvn -Dtest=ObserverTest test
```

Run only the six pattern classes:

```sh
mvn -Dtest=FactoryMethodTest,BuilderTest,AdapterTest,FacadeTest,ObserverTest,StrategyTest test
```

Run collaboration scenarios:

```sh
mvn -Dtest=SmartHomeIntegrationTest test
```

## Where the former tests went

- `AutomationTest`: Observer, Strategy, Builder, device/controller tests and integration scenarios.
- `SmartHomeBuilderTest`: `BuilderTest`.
- `AdapterFacadeIntegrationTest`: `AdapterTest` and `FacadeTest`.
- `FacadeObserverIntegrationTest`: `FacadeTest` and `SmartHomeIntegrationTest`.
- `ObserverResilienceTest`: `ObserverTest`, `FacadeTest`, `SmartHomeControllerTest` and `SmartHomeIntegrationTest`.
- `FactoryMethodTest`: retained in the package that mirrors the production factory package.
