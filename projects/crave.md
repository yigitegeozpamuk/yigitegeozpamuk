[← Portfolio](../README.md)

# CRAVE

A mobile-first app for discovering short food videos and keeping the dishes you want to come back to.

![CRAVE, food discovery](../assets/crave-card.svg)

### From the feed to a collection

A viewer can browse the feed before creating an account. When a dish is worth keeping, a signed-in viewer can organize the video in a collection. The **Vault** lets them search their saved videos and sort them by name or recency. A saved clip has a place to go after it leaves the feed.

### How the feed works

The app uses Next.js, TypeScript and Supabase. Its discovery logic filters videos by duration, ranks candidates and varies adjacent food categories when there are alternatives. The taste profile uses signals from viewing, skipping and saving.

One test captures a small but visible design decision. Given four clips grouped into two categories, the diversification function alternates the categories. Other tests cover the 10- and 45-second duration boundaries and check that ranking preserves the original list.

*Private project in development.*
