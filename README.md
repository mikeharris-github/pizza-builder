# Pizza Builder API

[![Lint API spec](https://github.com/mikeharris-github/pizza-builder/actions/workflows/lint-spec.yml/badge.svg)](https://github.com/mikeharris-github/pizza-builder/actions/workflows/lint-spec.yml)

A small API for ordering pizzas: pick a size, a crust and up to 3 toppings, get a price, then place the order. It's a learning project, so no real pizzas or payments are involved.

## Why I built this

I'm a product manager who works on platforms and technical tools. I used to manage an API developer portal, where other teams built the APIs. I built Pizza Builder to work through every step myself, end to end: designing and building an API, a developer portal where people can sign up and get keys, and an MCP server so AI agents can use the API too.

- **Developer experience:** a quickstart built for a fast first call, consistent errors that tell you how to fix the problem, and an API key setup that's easy to run locally.
- **Developer onboarding:** a small developer portal that takes you from sign-up to a sandbox key, an identity check (simulated) and a production key.
- **Spec first:** the OpenAPI contract was written and reviewed before any code.
- **Governance:** the spec is linted against a set of rules, including one that every API must define authentication.
- **AI access:** an MCP server whose tools call the API, so an AI assistant like Claude can quote and order pizzas through it. Each tool and input is described for an AI caller, and errors tell the AI how to fix its own requests.
- **AI safeguards:** getting a price and placing an order are separate steps, so a person can see the price before an AI commits any money.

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

If it works, you'll see three sizes (small, medium and large) as JSON. `local-dev-key` is a demo key for running the service on your own computer. You can also [get your own key](#api-keys).

**3. Get a quote**

Now ask for a price on a large pan pizza with pepperoni and jalapeños. Nothing is ordered yet.

```
curl -X POST http://localhost:8080/quotes \
  -H "x-api-key: local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"size": "large", "crust": "pan", "toppings": ["pepperoni", "jalapenos"]}'
```

The service sends back a quote with an id, a name, the total price and when the quote expires. Your `id` and times will be different.

```json
{
  "id": "qt_8f3k2m",
  "name": "The Spicy Pan",
  "size": "large",
  "crust": "pan",
  "toppings": ["pepperoni", "jalapenos"],
  "price": 16.50,
  "expiresAt": "2026-12-19T19:45:00Z"
}
```

**4. Place the order**

Send the quote's id within 15 minutes. Replace `qt_8f3k2m` with the id you got back.

```
curl -X POST http://localhost:8080/orders \
  -H "x-api-key: local-dev-key" \
  -H "Content-Type: application/json" \
  -d '{"quoteId": "qt_8f3k2m"}'
```

```json
{
  "id": "ord_4h7p1x",
  "quoteId": "qt_8f3k2m",
  "name": "The Spicy Pan",
  "price": 16.50,
  "status": "placed",
  "placedAt": "2026-12-19T19:32:10Z"
}
```

Run the same order again and you'll get a `quote_already_used` error, because each quote can only be ordered once.

## Endpoints

| Method | Path | What it does |
|---|---|---|
| POST | `/developers` | Sign up and get a sandbox key (no key needed) |
| GET | `/sizes` | List pizza sizes and their base prices |
| GET | `/crusts` | List crusts and what each adds to the price |
| GET | `/toppings` | List toppings, their categories and prices |
| POST | `/quotes` | Get a price for a pizza (nothing is ordered) |
| GET | `/quotes/{id}` | Look up a quote |
| POST | `/orders` | Order the pizza in a quote |
| GET | `/orders/{id}` | Look up an order |

The full contract is in [`openapi.yaml`](openapi.yaml).

### Rules for quoting a pizza

- `size` and `crust` are required. Use the `id` values from `GET /sizes` and `GET /crusts`.
- `toppings` is optional, up to 3. For a plain cheese pizza, send no toppings: leave `toppings` out or send an empty list `[]`.
- To double a topping, list it twice. Each one counts toward the 3.
- Price = the size's base price + the crust's extra price + each topping's price.

### Rules for ordering

- You can only order from a quote. There's no call that orders a pizza in one step.
- A quote expires after 15 minutes. To change that, set `pizza.quote-ttl` in `application.properties`.
- Each quote can be ordered once, so repeating an order request can't create a second order.
- If a quote was already ordered, ordering it again always returns `quote_already_used`, even after the quote's 15 minutes are up. The error includes the id of the existing order.
- The price charged is always the quoted price. The caller sends only the quote's id, never a price.

Quotes and orders are stored in memory, so they're cleared when the service restarts.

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
| 400 | `missing_size`, `unknown_size`, `missing_crust`, `unknown_crust`, `too_many_toppings`, `unknown_topping`, `missing_quote_id`, `missing_email`, `invalid_email`, `invalid_json` |
| 401 | `invalid_api_key` |
| 403 | `product_not_approved` |
| 404 | `quote_not_found`, `order_not_found`, `unknown_path` |
| 405 | `method_not_allowed` |
| 409 | `quote_expired`, `quote_already_used` |

## Webhooks

The service can tell your app when a quote expires, so your app doesn't have to keep checking. When a quote passes its expiry time without being ordered, the service sends a POST to your URL:

```json
{
  "id": "evt_3f2a9c...",
  "type": "quote.expired",
  "created": "2026-12-21T17:55:30Z",
  "data": {
    "quoteId": "qt_8f3k2m",
    "name": "The Spicy Pan",
    "price": 16.50,
    "expiresAt": "2026-12-21T17:55:00Z"
  }
}
```

Answer with any 2xx status to say you received it. The service checks for expired quotes once a minute, so the event can arrive up to about a minute after the quote expires.

**Try it:** get a free test URL from [webhook.site](https://webhook.site), then start the service with that URL and a 1-minute expiry:

```
PIZZA_QUOTE_TTL=1m PIZZA_WEBHOOK_URL="your-test-url" mvn spring-boot:run
```

Get a quote, don't order it, and watch the event arrive. Webhooks are off unless you set a URL.

**Not built yet:** signed events (so you can check they're genuine), retries when your app is down, and a way for developers to register their own URLs.

## API keys

Every request needs a key in the `x-api-key` header, except the one that gets you a key. Keys go in a header, not the URL, because URLs end up in browser history and server logs.

### Get your own key

**From the sign-up page:** start the service, then open `http://localhost:8080/signup.html` and enter an email. This is a demo, so use a made-up one, not a real one. You'll get a sandbox key and two ways to test it: a button on the page, or a curl command with your key already filled in.

**From the API:** the page calls `POST /developers`, and you can call it yourself.

```
curl -X POST http://localhost:8080/developers \
  -H "Content-Type: application/json" \
  -d '{"email": "dev@example.com"}'
```

You'll get back a sandbox key that works right away. Yours will be different.

```json
{
  "email": "dev@example.com",
  "apiKey": "pb_test_EXAMPLE"
}
```

Now make a call with it. Replace `pb_test_EXAMPLE` with the whole key you got back.

```
curl http://localhost:8080/sizes -H "x-api-key: pb_test_EXAMPLE"
```

Signing up again with the same email gives you a second key. Keys from sign-up are saved in a small database file (H2) in `service/data/`, so they keep working after a restart. That folder is never committed. To start over, stop the service and delete it.

The database saves a hash of each key (a scrambled, one-way version) and its last four characters, never the whole key, so a stolen copy of it has no working keys. That also means the service can't show you a key again, so copy it when you sign up. If you lose it, sign up again for a new one.

**Not built yet:** email verification and limits on sign-ups. Without those limits, anyone who can reach the service can create keys, so add them before hosting it for others.

### Sign in and see your keys

Once you've signed up, open `http://localhost:8080/signin.html` and enter the same email. There's no password: the service makes a one-time link that works for 10 minutes. This demo doesn't send emails, so look for the link in the Terminal window running the service, then open it in your browser.

You'll land on a dashboard that lists your keys by their last four characters and the date you made them, lets you create a production key, and shows which products you can use in production. You stay signed in for 7 days, or until you click **Sign out**.

- **A key is for code, a session is for a person.** Your code sends an API key with each request. The dashboard uses a session cookie, so it never needs your key.
- **The page never says whose keys it wants.** The service works that out from the session, so one developer can't ask for another's keys.
- **The same message for every email.** The sign-in page doesn't reveal whether an email has an account.
- **Signing out ends the session in the database,** not just in your browser, so a copied cookie stops working too.

**Before hosting this for others:** send the link by email and stop writing it to the log, because anyone who has the link can sign in.

### Get a production key

A real platform often checks who you are before you go live, especially if money or personal data is involved. A pizza API doesn't need that. I built it to work through how it should feel for a developer.

**The check is simulated, so never enter real information.** Sign in and choose **Create a production key** on the dashboard. It works with the Store Locator API right away. For Pizza Builder and Loyalty, choose **Get verified**, then **Just me** or **My business**. Make up everything on the form.

**Just me** checks one person. The industry calls this KYC (know your customer). The fake Social Security number decides the result:

| Number | Result |
|---|---|
| `000-12-0000` | Approved. Production keys work with Pizza Builder. |
| `000-12-2222` | We need one more thing. Fix the number and submit again. You get 3 tries in total. |
| `000-12-1111` | We couldn't verify you. Your sandbox key still works. |

**My business** makes two checks, called KYB (know your business): is the business real, and who's behind it? The owner gets the same check as above, and both have to pass. The fake tax ID decides the business part:

| Tax ID | Result |
|---|---|
| `00-0120000` | The business passes. |
| `00-0122222` | We need one more thing about the business. |
| `00-0121111` | We couldn't verify the business. |

Production keys start with `pb_prod_` and are shown once, like sandbox keys. To try another result, choose **Start over**, which is there only for the demo.

- **You can build before you're verified.** Your sandbox key works right away and keeps working, whatever the result.
- **You know what to expect.** The page lists the steps before you start, and the dashboard always shows your status and what to do next.
- **"Needs info" is a pause, not a rejection.** You fix the one thing that's wrong, even if you leave and come back later.
- **Your answers are never saved.** The database keeps only the result and the number of tries. Social Security numbers that don't start with 000, and tax IDs that don't start with 00, are turned away, because real ones never start that way.
- **The check matches the risk.** One production key works for every product, but each product has its own rule. The Store Locator API only has public data, so any production key works. Pizza Builder places orders and the Loyalty API has customer data, so the key's owner has to be verified first. It's one check for both. Until then, they answer with a 403 `product_not_approved`.
- **The rule lives in the service, not only on the page.** It's checked on every call, so a change takes effect right away. A new product starts out locked until someone sets its rule.

**A shortcut I took:** the business form asks whoever is signing up for the owner's personal details. In a real company, the developer probably doesn't have those and shouldn't see them. A better version would send the owner a private link to fill in their own part.

**Not built yet:** that link for owners, checks for more than one owner, and separate data for sandbox and production. Right now both kinds of keys reach the same API. A real version would also send people to a verification company's own page, so the service never handles their details.

### Set keys yourself

The service also accepts the keys listed in `service/src/main/resources/application.properties`:

```
pizza.api-keys=local-dev-key
```

To use your own keys, list them separated by commas, or set the `PIZZA_API_KEYS` environment variable, which overrides the file. If you host your own copy, set real keys in your host's settings and never commit them to the repo.

## Use it from an AI assistant (MCP server)

The `mcp-server/` folder has an MCP server that lets an AI assistant like Claude use the API. MCP (Model Context Protocol) is a standard way for AI apps to connect to tools. You ask in plain language ("how much is a large deep dish with sausage?"), and Claude picks the right tool and fills in the inputs.

```
You → Claude → MCP server (pizza_server.py) → Pizza Builder API → back up the chain
```

The MCP server doesn't hold any business rules. It passes requests to the API, so an AI caller gets the same rules and the same `fix` messages as a developer calling the API directly.

### Tools

| Tool | What it does | API call |
|---|---|---|
| `list_sizes` | List pizza sizes and their base prices | `GET /sizes` |
| `list_crusts` | List crusts and what each adds to the price | `GET /crusts` |
| `list_toppings` | List toppings, their categories and prices | `GET /toppings` |
| `quote_pizza` | Get a price for a pizza. Nothing is ordered | `POST /quotes` |
| `get_quote` | Look up a quote by its id | `GET /quotes/{id}` |
| `place_order` | Order the pizza in a quote, after the user says yes | `POST /orders` |
| `get_order` | Look up an order by its id | `GET /orders/{id}` |

Each tool and each input has a description written for an AI caller, since that's all the AI sees when it decides what to call and what to send.

### Quote first, then order

If an AI can spend money, the person should see the price first. An order takes two steps:

1. **You ask for a pizza.** The AI calls `quote_pizza` and shows you the pizza, the price and when the quote expires.
2. **You say yes.** The AI calls `place_order` with that quote's id.

There are two kinds of safeguards behind this:

- **Guidance for the AI:** the `place_order` description tells the AI to wait for a clear yes, and each tool has a hint saying whether it only looks things up or commits money. The AI app can use those hints to decide when to ask you first. An AI could still ignore guidance.
- **Rules in the API:** an order needs a real quote that hasn't expired or been used, and the price comes from the quote. The API enforces these no matter what the AI does.

The API can't tell whether a person actually said yes. That step depends on the AI and the app you use it in.

### Setup (Claude desktop app on a Mac)

**You need:** the service running (see [Quickstart](#quickstart)) and [uv](https://docs.astral.sh/uv/), a Python tool runner. Check with `uv --version`.

**1. Add the server to the Claude app's config.** The file is `~/Library/Application Support/Claude/claude_desktop_config.json`. Add a `pizza` entry under `mcpServers`, with the full path to `pizza_server.py` on your computer:

```json
{
  "mcpServers": {
    "pizza": {
      "command": "uv",
      "args": [
        "run", "--frozen",
        "--with", "mcp[cli]==2.3.0",
        "--with", "httpx",
        "mcp", "run",
        "/full/path/to/pizza-builder/mcp-server/pizza_server.py"
      ]
    }
  }
}
```

If the file already has other servers, add `pizza` next to them, with a comma between entries. If the app can't find `uv`, use its full path (find it with `which uv`). Quit the app before editing, since it also writes to this file.

**Optional: use your own key.** The server uses the shared demo key unless you give it one. To use yours, [sign up for a sandbox key](#get-your-own-key), then add an `env` block to the `pizza` entry, after `args`:

```json
"env": {
  "PIZZA_API_KEY": "pb_test_EXAMPLE"
}
```

With your own key, the funnel page (`http://localhost:8080/funnel.html`) counts these calls as coming from an AI agent. Calls with the demo key aren't counted, because it doesn't belong to one developer. Keep your key in this file, not in the repo.

**2. Restart the Claude app** (quit and reopen). It starts the server and reads its list of tools.

**3. Try it.** Ask Claude: "What toppings can I put on a pizza?" or "Order me a large pan pizza with pepperoni and jalapeños." For the order, Claude should show you the price and wait for your yes.

### When something goes wrong

- **The service isn't running:** the tools return a clear message saying the API can't be reached and how to start it, instead of a generic error.
- **The request breaks a rule** (like 4 toppings): the API's error, including its `fix`, goes straight back to the AI, so it can correct the request itself.
- **A quote expired:** the AI gets a new quote and should ask you again, since the price may have changed.
- **A quote or order can't be found:** both are cleared when the service restarts, so ids from before a restart no longer work.

### Before hosting this for others

Right now the MCP server runs only on your own computer. Before putting it in front of real users, it would need more safeguards: a sign-in for each customer instead of one shared demo key, permissions that separate reading the menu from placing orders, and rate and spending limits.

## Project layout

```
openapi.yaml       The API contract (OpenAPI 3.0)
.spectral.yaml     Lint rules for the spec
service/           The Spring Boot service that implements the API
mcp-server/        The MCP server that lets an AI assistant use the API
```

Inside `service/src/main/java/com/mikeharris/pizzabuilder/`:

- **Controllers** (`*Controller.java`) handle the web part: which URL, what comes in, what goes out.
- **`QuoteService`** checks the pizza rules, adds up the price and names the pizza.
- **`OrderService`** places orders and enforces the quote rules: single use, not expired.
- **`QuoteExpiryChecker`** checks for expired quotes once a minute and sends the `quote.expired` webhook.
- **`MenuRepository`** holds the menu data in one place.
- **`DeveloperService`** signs up developers and creates their sandbox keys.
- **`ApiKeyStore`** checks and saves API keys. Sign-up keys go in the database; its table is defined in `service/src/main/resources/schema.sql`.
- **`VerificationService`** makes the simulated identity decision and counts tries. **`VerificationStore`** saves only the result.
- **`ProductionKeyService`** creates production keys for anyone who's signed in.
- **`SignInService`** makes one-time sign-in links, starts sessions and ends them.
- **`SignInCodeStore`** and **`SessionStore`** save sign-in codes and sessions in the database, as hashes.
- **`ApiKeyInterceptor`** checks the API key, and whether it's approved for that product, before any controller runs, except for the developer portal's pages and the endpoints they use.

## Linting the spec

The spec is checked against the rules in `.spectral.yaml`, including the built-in OpenAPI rules and a rule that every API must define authentication. To run it:

```
npx @stoplight/spectral-cli lint openapi.yaml
```

This needs Node.js.

The same check runs automatically on GitHub for every push and pull request (see `.github/workflows/lint-spec.yml`). If the spec breaks a rule marked as an error, the check fails.
