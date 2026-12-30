import os
from typing import Annotated

import httpx
from mcp.server import MCPServer
from mcp.types import ToolAnnotations
from pydantic import Field

mcp = MCPServer("pizza")

PIZZA_API = "http://localhost:8080"
# Your own key, from the PIZZA_API_KEY setting. Without one, use the shared demo key.
# The demo key works, but it isn't tied to a developer, so its calls aren't tracked.
API_KEY = os.environ.get("PIZZA_API_KEY") or "local-dev-key"

# Tells the API these calls came from an AI agent, not a developer's own code.
CALL_SOURCE = "ai_agent"

# Hints that tell the AI app what kind of tool this is, so it can decide when to
# ask the person first. They're only hints: the hard rules (a quote is single-use
# and expires) are enforced by the API.
LOOK_UP = ToolAnnotations(read_only_hint=True)
MAKES_QUOTE = ToolAnnotations(read_only_hint=False, destructive_hint=False)
COMMITS_MONEY = ToolAnnotations(read_only_hint=False, destructive_hint=True)


def call_api(method: str, path: str, body: dict | None = None) -> str:
    """Send one request to the Pizza Builder API and return its JSON as text.
    If the API can't be reached, return a clear error instead of crashing."""
    try:
        response = httpx.request(
            method,
            f"{PIZZA_API}{path}",
            headers={"x-api-key": API_KEY, "x-call-source": CALL_SOURCE},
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


@mcp.tool(annotations=LOOK_UP)
def list_sizes() -> str:
    """List the pizza sizes available in the Pizza Builder API, with each
    size's id, diameter in inches and base price. Use this to get valid size
    ids before quoting a pizza."""
    return call_api("GET", "/sizes")


@mcp.tool(annotations=LOOK_UP)
def list_crusts() -> str:
    """List the crusts available in the Pizza Builder API, with each crust's
    id and the extra price it adds (0 means no extra charge). Use this to get
    valid crust ids before quoting a pizza."""
    return call_api("GET", "/crusts")


@mcp.tool(annotations=LOOK_UP)
def list_toppings() -> str:
    """List the toppings available in the Pizza Builder API, with each
    topping's id, category (meat, veggie or cheese) and price. Use this
    to check which toppings exist before quoting a pizza."""
    return call_api("GET", "/toppings")


@mcp.tool(annotations=MAKES_QUOTE)
def quote_pizza(
    size: Annotated[str, Field(description='A size id from list_sizes, e.g. "large".')],
    crust: Annotated[
        str,
        Field(description='A crust id from list_crusts, e.g. "pan".'),
    ],
    toppings: Annotated[
        list[str] | None,
        Field(
            description=(
                'Up to 3 topping ids from list_toppings, e.g. ["pepperoni", "onions"]. '
                "To double a topping, list it twice (each counts toward the 3). "
                "Leave it out or send an empty list for a plain cheese pizza."
            )
        ),
    ] = None,
) -> str:
    """Get a price for a pizza. Nothing is ordered and no money is spent.
    Returns a quote with its id, the pizza's name, the total price and when the
    quote expires (15 minutes after it's made). Show the user the pizza, the
    total price and the expiry time. To order it, use place_order, but only
    after the user says yes. If something isn't valid, returns an error with a
    `fix` that says what to change."""
    return call_api(
        "POST", "/quotes", {"size": size, "crust": crust, "toppings": toppings or []}
    )


@mcp.tool(annotations=LOOK_UP)
def get_quote(
    quote_id: Annotated[
        str,
        Field(description='The quote id returned by quote_pizza, e.g. "qt_8f3k2m".'),
    ],
) -> str:
    """Look up a quote made earlier with quote_pizza: the pizza, its total price
    and when the quote expires. Doesn't say whether the quote was already
    ordered. Quotes are cleared when the Pizza Builder service restarts."""
    return call_api("GET", f"/quotes/{quote_id}")


@mcp.tool(annotations=COMMITS_MONEY)
def place_order(
    quote_id: Annotated[
        str,
        Field(description='The id of the quote the user approved, e.g. "qt_8f3k2m".'),
    ],
) -> str:
    """Order the pizza in a quote. This commits the user's money. Before calling
    it, show the user the pizza, the total price and when the quote expires, and
    wait for a clear yes to that quote. A request like "order me a pizza" is not
    a yes, because the user hasn't seen the price yet. Each quote can be ordered
    once. If it expired, get a new quote and ask the user again, since the price
    may have changed. If it was already ordered, don't order again: look up the
    existing order with get_order."""
    return call_api("POST", "/orders", {"quoteId": quote_id})


@mcp.tool(annotations=LOOK_UP)
def get_order(
    order_id: Annotated[
        str,
        Field(description='The order id returned by place_order, e.g. "ord_4h7p1x".'),
    ],
) -> str:
    """Look up an order placed earlier with place_order: the pizza, the price
    charged, the status and when it was placed. Orders are cleared when the
    Pizza Builder service restarts."""
    return call_api("GET", f"/orders/{order_id}")


if __name__ == "__main__":
    mcp.run()
