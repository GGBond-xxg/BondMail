# BondMail public pages

Build with `node website/build.mjs`. No dependencies, scripts, tracking pixels or remote fonts are required by the generated pages.

Deploy `dist` as Cloudflare Worker static assets named `bondmail-site`. Route only `maili.eu.cc/bondmail/*` to this Worker, preserving the existing `cloud-mail` custom domain and `bondmail-push` service. Files retain the `/bondmail/` prefix because Worker routes do not strip it. Cloudflare static assets serve extensionless HTML URLs.

Google OAuth branding URLs:

- https://maili.eu.cc/bondmail/
- https://maili.eu.cc/bondmail/privacy
- https://maili.eu.cc/bondmail/terms

The public support address comes from the existing Google OAuth user-support email. The logo comes from the Android launcher asset. Privacy content was checked against the OAuth manager, mail repository, Android manifest, AI/translation documentation and push service source. Revisit this content when data flows change, especially third-party AI processing.

The site does not by itself complete restricted Gmail scope verification. Domain ownership, scope justification and any requested demonstration or security review are separate Google verification steps.
