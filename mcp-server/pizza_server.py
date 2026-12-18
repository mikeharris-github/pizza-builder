import httpx
from mcp.server import MCPServer

mcp = MCPServer("pizza")

PIZZA_API = "http://localhost:8080"
API_KEY = "local-dev-key"

API_DOWN_MESSAGE = (
    "Error: can't reach the Pizza Builder API at " + PIZZA_API + ". "
    "The service is probably not running. Fix: in Terminal, go to "
    "pizza-builder/service and run `mvn spring-boot:run`, then try again."
)


@mcp.tool()
def list_toppings() -> str:
    """List the toppings available in the Pizza Builder API, with each
    topping's id, category (meat, veggie or cheese) and price. Use this
    to check which toppings exist before building a pizza."""
    try:
        response = httpx.get(
            f"{PIZZA_API}/toppings", headers={"x-api-key": API_KEY}, timeout=5
        )
    except httpx.ConnectError:
        return API_DOWN_MESSAGE
    except httpx.TimeoutException:
        return "Error: the Pizza Builder API took too long to respond (over 5 seconds). Try again."
    return response.text


if __name__ == "__main__":
    mcp.run()
