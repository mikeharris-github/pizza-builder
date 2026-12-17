# Pizza Builder API

A small API for building pizzas: pick a size, a crust and up to 3 toppings, and get back your pizza with a name and a price.

## Why I built this

I'm a product manager with years of experience working on API platforms, developer portals and developer tools. I built Pizza Builder to work through every step of an API myself, end to end:

- **Spec first:** the OpenAPI contract was written and reviewed before any code.
- **Governance:** the spec is linted against a set of rules, including one that every API must define authentication.
- **Developer experience:** a quickstart built for a fast first call, consistent errors that tell you how to fix the problem, and an API key setup that's easy to run locally.

Next up: an MCP tool on top of the API, so an AI assistant like Claude can build pizzas through it.

## Quickstart

Goal: your first successful call in a few minutes.

**You need:** Java 17 or newer and Maven. Check with `java -version` and `mvn -v`.

**1. Start the service**

```
cd service
mvn spring-boot:run
```

The first run downloads Spring Boot, so give it a minute or two. It's ready when you see `Started PizzaBuilderApplication`. Leave this window open; press Control+C to stop the service.

**2. Make your first call**

Open a second terminal window and run this request to list the pizza sizes:

```
curl http://localhost:8080/sizes -H "x-api-key: local-dev-key"
```

If it works, you'll see three sizes (small, medium and large) as JSON. `local-dev-key` is a demo key for running the service on your own computer (see [API keys](#api-keys)).

**3. Build a pizza**

Now send a POST request with your order: a large pan pizza with pepperoni and jalapeños.

```
curl -X POST http://localhost:8080/pizzas \
  -H "x-api-key: local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"size": "large", "crust": "pan", "toppings": ["pepperoni", "jalapenos"]}'
```

If everything works, the service sends back your pizza with an id, a name and the total price. Your `id` will be different.

```json
{
  "id": "pz_8f3k2m",
  "name": "The Spicy Pan",
  "size": "large",
  "crust": "pan",
  "toppings": ["pepperoni", "jalapenos"],
  "price": 16.50
}
```

## Endpoints

| Method | Path | What it does |
|---|---|---|
| GET | `/sizes` | List pizza sizes and their base prices |
| GET | `/crusts` | List crusts and what each adds to the price |
| GET | `/toppings` | List toppings, their categories and prices |
| POST | `/pizzas` | Build a pizza |
| GET | `/pizzas/{id}` | Look up a pizza you built |

The full contract is in [`openapi.yaml`](openapi.yaml).

### Rules for building a pizza

- `size` and `crust` are required. Use the `id` values from `GET /sizes` and `GET /crusts`.
- `toppings` is optional, up to 3. For a plain cheese pizza, send no toppings: leave `toppings` out or send an empty list `[]`.
- To double a topping, list it twice. Each one counts toward the 3.
- Price = the size's base price + the crust's extra price + each topping's price.

Pizzas are stored in memory, so they're cleared when the service restarts.

## Errors

Every error has the same shape, so you can handle them all the same way:

```json
{
  "code": "unknown_topping",
  "message": "We don't have a topping called \"pineapple\".",
  "field": "toppings",
  "fix": "Call GET /toppings to see the toppings you can choose."
}
```

| Status | Codes |
|---|---|
| 400 | `missing_size`, `unknown_size`, `missing_crust`, `unknown_crust`, `too_many_toppings`, `unknown_topping`, `invalid_json` |
| 401 | `invalid_api_key` |
| 404 | `pizza_not_found` |

## API keys

Every request needs a key in the `x-api-key` header. Keys go in a header, not the URL, because URLs end up in browser history and server logs.

The keys the service accepts are set in `service/src/main/resources/application.properties`:

```
pizza.api-keys=local-dev-key
```

To use your own keys, list them separated by commas, or set the `PIZZA_API_KEYS` environment variable, which overrides the file. If you host your own copy, set real keys in your host's settings and never commit them to the repo.

## Project layout

```
openapi.yaml       The API contract (OpenAPI 3.0)
.spectral.yaml     Lint rules for the spec
service/           The Spring Boot service that implements the API
```

Inside `service/src/main/java/com/mikeharris/pizzabuilder/`:

- **Controllers** (`*Controller.java`) handle the web part: which URL, what comes in, what goes out.
- **`PizzaService`** holds the business logic: the rules, the price math and the pizza names.
- **`MenuRepository`** holds the menu data in one place.
- **`ApiKeyInterceptor`** checks the API key before any controller runs.

## Linting the spec

The spec is checked against the rules in `.spectral.yaml`, including the built-in OpenAPI rules and a rule that every API must define authentication. To run it:

```
npx @stoplight/spectral-cli lint openapi.yaml
```

This needs Node.js.
