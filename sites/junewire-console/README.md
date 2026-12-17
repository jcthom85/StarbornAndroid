# Junewire Studio Console

The Hold the Stars workspace combines a publishing calendar, private asset staging, and beta feedback triage. A single Worker serves the console. D1 holds campaign, asset, and feedback records. R2 stores the staged files.

## Local preview

```sh
npm ci
npm run db:local
npm run dev
```

Open <http://127.0.0.1:8787/>. The loopback preview uses a local database and bucket under `.wrangler/`. Run `npm test` to verify the marketing and beta workflows against isolated local bindings.

### Marketing

Create a campaign with a destination URL, then add a post. From the draft, choose **Stage media** to upload and attach files in one step. Posts keep the caption, channel, publish date, status, published URL, and a views/clicks snapshot. The draft shows a tagged campaign link. Retrieve staged originals via **Download** when publishing.

Staging supports images and videos up to 1 GB per file and 8 GB across this library, including in-progress uploads. The console sends 8 MiB parts to private R2 through the authenticated Worker. Select the same file to resume. MP4 or WebM is the most predictable browser preview. If a MOV cannot play in your browser, the original remains available for download. Detach an asset from posts before removing it.

### Beta

Open the existing beta feedback inbox and export a CSV. Import the file from **Beta** to create triage records. Reimporting a report preserves its triage. The console copies the report and game context. The source inbox holds the optional reply email and screenshot link. For exports over 500 reports or 512 KB, export smaller groups using the inbox filters.

Use **Release builds** to record the active version. Set a report's severity, link an issue, and record the build to retest.

## Production on Cloudflare

1. Use the Junewire Cloudflare account with Workers, D1, and R2 access. R2 activation is a metered subscription with included free usage. Confirm the account can use R2 before provisioning media.
2. Create a D1 database named `junewire-console` and a private R2 Standard bucket named `junewire-staging`. Keep public R2 endpoints disabled. These commands create the resources on the authenticated account.

   ```sh
   npx wrangler d1 create junewire-console
   npx wrangler r2 bucket create junewire-staging --storage-class Standard
   ```

3. In Cloudflare Zero Trust, create a self-hosted Access app for all paths on `admin.junewiregames.com`. Set its Allow policy to the studio owner's exact email and enable the chosen login method. Save the application's audience tag and the Zero Trust team hostname.
4. Copy `wrangler.jsonc` to `wrangler.production.jsonc`. Set the real D1 database ID, add the custom domain route below, and add the production variables. Keep `workers_dev` and `preview_urls` disabled.

   ```json
   {
     "routes": [{ "pattern": "admin.junewiregames.com", "custom_domain": true }],
     "vars": {
       "ACCESS_TEAM_HOST": "your-team.cloudflareaccess.com",
       "ACCESS_AUD": "the-access-application-audience-tag",
       "ADMIN_EMAIL": "the-email-in-the-allow-policy"
     }
   }
   ```

5. Apply the migration and deploy.

   ```sh
   npx wrangler d1 migrations apply DB --config wrangler.production.jsonc --remote
   npm run deploy
   ```

6. Verify that a signed-out request to the homepage and media routes goes through Access. Sign in and verify a campaign draft, an image and video upload, and a preview and download on the custom domain.

The library cap limits this app's reserved storage. Cloudflare measures R2 usage across the account, including other buckets and request activity.
