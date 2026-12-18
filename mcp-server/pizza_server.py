import httpx
from mcp.server import MCPServer

mcp = MCPServer("pizza")

PIZZA_API = "http://localhost:8080"
API_KEY = "local-dev-key"


def call_api(method: str, path: str, body: dict | None = None) -> str:
    """Send one request to the Pizza Builder API and return its JSON as text.
    If the API can't be reached, return a clear error instead of crashing."""
    try:
        response = httpx.request(
            method,
            f"{PIZZA_API}{path}",
            headers={"x-api-key": API_KEY},
            json=body,
            timeout=5,
        )
    except httpx.ConnectError:
        return (
            f"Error: can't reach the Pizza Builder API at {PIZZA_API}. "
            "The service is probably not running. Fix: in Terminal, go to "
            "pizza-builder/service and run `mvn spring-boot:run`, then try again."
        )
    except httpx.TimeoutException:
        return "Error: the Pizza Builder API took too long to respond (over 5 seconds). Try again."
    return response.text


@mcp.tool()
def list_toppings() -> str:
    """List the toppings available in the Pizza Builder API, with each
    topping's id, category (meat, veggie or cheese) and price. Use this
    to check which toppings exist before building a pizza."""
    return call_api("GET", "/toppings")


@mcp.tool()
def build_pizza(size: str, crust: str, toppings: list[str] | None = None) -> str:
    """Build a pizza in the Pizza Builder API. Returns the new pizza with its
    id, a fun name and the total price. If something isn't valid, returns an
    error with a `fix` that says what to change.

    Args:
        size: The size id: "small", "medium" or "large".
        crust: The crust id: "thin", "hand-tossed", "pan", "stuffed" or "deep-dish".
        toppings: Up to 3 topping ids from list_toppings, e.g. ["pepperoni", "onions"].
            To double a topping, list it twice (each counts toward the 3).
            Leave it out or send an empty list for a plain cheese pizza.
    """
    return call_api(
        "POST", "/pizzas", {"size": size, "crust": crust, "toppings": toppings or []}
    )


if __name__ == "__main__":
    mcp.run()
