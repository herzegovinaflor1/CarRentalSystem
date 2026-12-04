# Technical Exercise
Please design and implement a simulated Car Rental system using object-oriented principles.

## Requirements:
- The system should allow reservation of a car of a given type at a desired date and time
for a given number of days.
- There are 3 types of cars (Sedan, SUV and van)
- The number of cars of each type is limited
- Use unit tests to prove the system satisfies the requirements

## What was done

### The overall context

I approached this task as building the MVP for a newly launched local car rental service, where the primary goal is 
delivering core business value with minimal initial engineering overhead.

In this context, an MVP requires focusing on four key business drivers:
- Validating real booking demand and vehicle preferences early without over-engineering
- Keeping endpoints lean and decoupled so the contract can evolve cleanly as business requirements mature
- Avoiding heavy infrastructure or rigid abstractions that would slow down adjustments to pricing, fleet categories, or booking rules
- Establishing a clean, tested foundation that can scale quickly once traction is proven

### Design solution argumentations
- I implemented a lean, focused search functionality built around essential parameters (dates and car type). 
This establishes a clean extension point that can be easily scaled in the future with advanced filtering options—such as 
specific pick-up/drop-off locations, hourly breakdowns to support more complex pricing models as the business grows
- Localization has been intentionally omitted from the MVP scope
- Implemented the Transactional Outbox Pattern to reliably capture domain events. It provides a clean event 
stream for future customer behavior analytics and reporting.
- cache solution is as well for schematical purposes
- Introduced a backend caching layer to ensure fast response times and a smoother customer experience, helping 
offset potential database and compute bottlenecks on low-cost or resource-constrained infrastructure
- Admin that magic numbers exist and could be moved to yml config
- There are few places where virtual threads could be integrated, omitted them for simplicity