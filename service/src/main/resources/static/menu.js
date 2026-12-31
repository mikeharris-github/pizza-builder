// The portal's name and menu, shared by every page. To rename the portal or change
// the menu, edit this file only.
const PORTAL_NAME = "Mike's Developer Portal";

const MENU = [
  ["Home", "/"],
  ["Pizza Builder", "/pizza-builder.html"],
  ["Store Locator", "/store-locator.html"],
  ["Quickstart", "/quickstart.html"],
  ["API explorer", "/explorer.html"],
  ["Dashboard", "/dashboard.html"],
  ["Sign in", "/signin.html"],
];

// Who is signed in? The browser sends the session cookie by itself, and the service answers
// 401 if there isn't a valid one. Pages can use these too:
//   session.then((me) => ...)    me.email, or null if nobody is signed in
//   signedIn.then((yes) => ...)  just true or false
const session = fetch("/my-keys").then((response) => response.ok ? response.json() : null).catch(() => null);
const signedIn = session.then((me) => me !== null);

// Each page loads this file first thing inside <body>, so the menu lands at the top.
// The braces keep these names from clashing with the page's own code.
{
  const menu = document.createElement("nav");
  menu.setAttribute("aria-label", "Portal");
  // Pages that use the new design style the menu in portal.css. The rest still need these styles.
  // Once every page uses portal.css, everything about "styled" can go.
  const styled = document.querySelector('link[href="/portal.css"]') !== null;
  menu.className = "portal-menu";
  if (!styled) {
    menu.style.cssText = "display: flex; flex-wrap: wrap; gap: 4px 20px; padding-bottom: 12px; border-bottom: 1px solid #ccc;";
  }

  const name = document.createElement("strong");
  name.textContent = PORTAL_NAME;
  if (!styled) name.style.flexBasis = "100%"; // its own line, so the links fit below it
  menu.append(name);

  for (const [label, address] of MENU) {
    const link = document.createElement("a");
    link.textContent = label;
    link.href = address;
    // Marks the page you're on, for screen readers and with bold text.
    if (window.location.pathname === address) {
      link.setAttribute("aria-current", "page");
      if (!styled) link.style.fontWeight = "bold";
    }
    // "Sign in" stays hidden until we know you're signed out, so it never flashes by.
    if (address === "/signin.html") {
      link.hidden = true;
      signedIn.then((yes) => { link.hidden = yes; });
    }
    menu.append(link);
  }

  // SIGN OUT: only shows when you're signed in. The service deletes the session,
  // then we go to the home page.
  const signOut = document.createElement("button");
  signOut.type = "button";
  signOut.textContent = "Sign out";
  signOut.hidden = true;
  signedIn.then((yes) => { signOut.hidden = !yes; });

  const signOutError = document.createElement("span");
  signOutError.setAttribute("role", "alert");
  signOutError.style.color = "#b00020";

  signOut.addEventListener("click", async () => {
    signOutError.textContent = "";
    try {
      const response = await fetch("/sign-out", { method: "POST" });
      if (!response.ok) {
        signOutError.textContent = "We couldn't sign you out. Please try again.";
        return;
      }
      window.location.replace("/");
    } catch (problem) {
      signOutError.textContent = "We couldn't sign you out. Is the service still running?";
    }
  });
  menu.append(signOut, signOutError);

  document.body.prepend(menu);
}
