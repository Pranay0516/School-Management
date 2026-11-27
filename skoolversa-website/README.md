# Skoolversa Website

A standalone, responsive product introduction website for Skoolversa. It has no build step or
runtime dependencies; the artwork, styles, and interactions live in this folder.
The product tour includes a screenshot captured from the running, school-branded sign-in page.
The email placeholder in the screenshot is anonymized; the preview is labeled as a sample school.

The product tour lets visitors switch between real screenshots of the platform overview and
school-branded sign-in. School names and identifiers in the platform screenshot are sample data.
The sign-in screenshot's email placeholder is anonymized and labeled as sample school branding.
The “Try the demo” buttons link to the local Riverdale sample school and prefill its demo sign-in.
That link is for local development only and is not reachable by public visitors.

Open `index.html` directly, or from the repository root serve this folder locally:

```sh
python3 -m http.server 4300 --directory skoolversa-website
```

Then visit `http://localhost:4300`.
