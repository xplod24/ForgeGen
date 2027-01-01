## 3.14.0
**Feature** · every theme opens the app in its own way

### New
- **An opening for every theme:** the splash and the way onto the main screen now belong to the theme you chose, light or dark. If you already use a theme, the first start after this update still shows the anvil; from the next one on it is the theme's own.
- **Vice:** the sun rises between two palms, the name lights up like a neon sign, and the sunset opens like blinds.
- **Elemental:** a flame burns the screen open, a drop fills and the sea drains away, a sprout breaks the ground into falling stones, or gusts blow the clouds apart.
- **AnimeHero:** the Ronin cuts the red sun in two, the Star Mage draws a magic circle and opens a star, and the Kitsune's foxfires light a mask before the shrine's doors slide open. My Picture opens with a comic's speed lines in your picture's colors.

### Fixed
- **Slow phones:** the main screen no longer flashes up for a moment before its opening animation, and a slow start no longer swallows the animation, also in the plain Forge theme.

## 3.13.0
**Feature** · three new themes: Vice, Elemental and AnimeHero, and later updates that run at full speed at once

### New
- **Themes:** Settings > Appearance > Theme shows every style as a small live preview. Each has a light and a dark version, and the art behind the screens is ForgeGen's own.
- **Vice:** a neon sunset over a city by the sea, or a pastel beach by day, with gradient buttons and outlined cards.
- **Elemental:** simple scenes and colors of fire, water, earth or air.
- **AnimeHero:** a wallpaper with a Ronin, a Star Mage or a Kitsune, or **My Picture**: any image on the phone. With this theme on, the wallpaper button over a full-screen image in the gallery uses that image. Set how much the picture is dimmed and whether the buttons take its color.
- **Moving Background:** sparks, petals, stars and the glittering sea move a little. It rests while the queue works, in battery saver and with Android's animations off, and has its own switch.

### Changed
- **Full speed right after an update:** starting with the next update, Android prepares ForgeGen while installing it. Settings then take about half the processor time and the start about a tenth less. Until now this waited until the phone had charged idle for a night.
- **Light, dark or as the phone** is now "Brightness" next to the styles, and works with all of them.

### Fixed
- **Typing a prompt** no longer draws the generation settings again with every letter.

## 3.12.0
**Overhaul** · a lighter app without the Remote Vault and Bridge, and HTTPS with your own certificate on any server

### New
- **HTTPS with your own certificate, on any server:** ForgeGen trusts the CA certificates you installed in Android's security settings, whatever your server's address is. Updates from GitHub still trust only public authorities.
- **Test says when the certificate is the problem:** if the phone does not know the CA of your server's certificate, the server dialog tells you to install it.

### Changed
- **Secure Remote Vault is gone.** If you used it, save the images you need to the phone before this update; the files on your vault server stay there.
- **ForgeGen Bridge is gone,** with its QR scanner and the camera permission. The extension on your server is left as it is, and generating, the queue and the gallery never needed it.
- **The built-in homelab certificate and "Install Homelab CA" are gone.** If your server used it, install its CA certificate on the phone: Security > Encryption & credentials > Install a certificate > CA certificate.

### Fixed
- **The memory meters in the top bar** show at large font sizes again: above 120 % an icon had taken their place.

## 3.11.1
**Bugfix** · trust the homelab CA directly in ForgeGen

### Fixed
- Connect to the homelab's HTTPS addresses with the verified homelab CA bundled in the app. HTTPS still verifies the certificate chain and server name.

## 3.11.0
**Feature** · guided homelab HTTPS setup and expanded Bridge model tools

### New
- **Install Homelab CA** is available in the connection and server address dialogs. ForgeGen verifies the certificate's SHA-256 fingerprint, saves the file in Downloads and opens Android's security settings for installation.
- Bridge administrators can create LoRA folders and edit a LoRA's Civitai Helper metadata.
- Queue a download using an exact Civitai or public Hugging Face file link and choose a destination subfolder when the server supports it. Select `civitai.red` or `civitai.com` for downloads by Civitai version and file.

### Changed
- ForgeGen accepts user-installed CAs for the homelab's addresses.
- Update the integration contract to ForgeGen Bridge 1.4.0 / API 1.0. Model details show the path relative to the model root. The delete confirmation includes the model's Civitai Helper metadata.

## 3.10.0
**Feature** · selected-file scans and administrator pairing for ForgeGen Bridge

### New
- Scan one explicitly selected server model by registered root and relative path, including on counts-only servers that allow this operation. Optional Civitai identification uses only that file and requires server authorization.
- Pair in administrator mode with an owner-issued admin_access invitation. The server grants all Bridge scopes; the phone cannot promote an ordinary invitation. Owner policies, Forge flags and protected resources still apply.

### Changed
- Show the pairing-only service separately from full Forge, with a clear explanation of unavailable server tools and the Refresh action after starting Forge.
- Update the pinned contract, generated DTOs, request validation and test fixtures to Bridge 1.2.0 / API 1.0, covering all 35 operations.

## 3.9.0
**Feature** · optional ForgeGen Bridge for paired server management

### New
- Enable ForgeGen Bridge separately for each server from Settings > Server. Once enabled, a compact card below the main menu opens its dedicated tools screen. Generation, the local queue and the IIB gallery work without the extension.
- Pair with an administrator-issued QR invitation, or paste its JSON. The app verifies the server identity before exchanging the invitation and keeps its device token encrypted outside backups and settings exports.
- Browse model counts, catalogs and details; scan, move or delete files when the server grants access. Counts-only servers retain their privacy restrictions.
- Track server downloads and operations, including progress, cancellation and explicit transfer retry. Optional Civitai search selects an exact model version, file and destination; downloads run on the server and the Civitai key stays there.
- Manage permitted extensions individually or in bulk, with confirmations, protected Bridge/built-in entries and separate current/next-start states. Changes require Forge's --enable-insecure-extension-access flag and the server's authorization.
- View server status, request unload/restart and manage paired devices and scopes. A restart acknowledgment is distinguished from a ready server.

### Changed
- Bridge requests use their own client, bounded foreground polling and persistent request keys. An interrupted acknowledgment can be retried without creating another operation; Bridge errors do not change the Forge connection profile.

## 3.8.0
**Feature** · a detailed gallery index bar and full-screen settings

### New
- A clickable index bar below the gallery tabs keeps the gallery-wide image count visible. Expand it for the current stage, update progress, remaining images, checked folders and unreadable generation data.
- Folder discovery and finalization show their stage without a misleading percentage. Interrupted updates retain their counts, and unreadable generation data does not hide images from the gallery.

### Changed
- The same Settings button now opens a dedicated screen with its own header and Back navigation. Search, categories, dialogs and the existing preference cards stay familiar.
- Settings use the full screen height. Returning restores the previous screen, while generation and the queue keep working in the background.

## 3.7.0-2
**Bugfix** · local server access on Android 17

### Changed
- On Android 17, ForgeGen checks local network access at startup and requests the missing Nearby devices permission once.
- Settings > Server > Connection shows the permission status and an Allow button, with a shortcut to Android settings after a permanent denial.

### Fixed
- Connections to servers on Wi-Fi or Ethernet can now receive the local network permission required by Android 17. After allowing access, ForgeGen retries the connection. Denying it does not prevent VPN connections.

## 3.7.0-1
**Polish** · Secure Remote Vault settings match the rest of the app

### Changed
- The vault uses the same rounded cards, preference rows and switches as the other settings.
- Server connection and saving options open separate settings windows with a Back button; long lists scroll.

## 3.7.0
**Feature** · optional encrypted storage on your own server, with recovery and a 24-hour trash

### New
- **Secure Remote Vault:** disabled by default. Connect your own HTTPS server from Settings > Backup & Data; ForgeGen works without it.
- Save a result manually, send selected Forge gallery images, automatically archive new results or import the entire gallery with a persistent transfer queue.
- Images, thumbnails and unchanged generation metadata are encrypted on the phone before upload. Server outages do not fail generation.
- A recovery code is shown once when the vault is created; explicitly export it as a text file if wanted. A replacement phone needs that code and the server connection file.
- Browsing requires the phone's screen lock; background transfers can continue while the phone is locked. Vault keys and transfers are excluded from app and Android backups.
- Vault-only trash keeps objects for 24 hours before removing their encrypted files and wrapped image keys. Previously exported copies and backups remain outside its control; forensic erasure on microSD is not guaranteed.
- A small ARM64/x86_64 server deployment, manual backup tool, server integrity tests and connected Compose visual checks.

### Changed
- CI and publication wait for the complete existing JVM harness, vault server and emulator checks. A reproducible full verification script includes the unit suite, connected UI tests and the R8 publication build.
- Android Gradle Plugin 9.4.1 and KSP 2.3.6, matching the locally verified toolchain.

## 3.6.2-1
**Polish** · the gallery's search looks for tags: in the positive or the negative prompt, as whole tags if you like, each one a chip you can take out

### New
- **Exact Tags:** a checkbox in the search panel. On, a tag must be a whole tag of the prompt: "cat" no longer finds "catgirl". Weights, "_" and capitals do not matter.
- **Every searched tag is a chip** above the images and in the search panel; its cross takes it out of the search at once.

### Changed
- **Positive and negative prompt apart:** the search panel has a field for each. Type several tags (a comma or Done adds one) and only images with all of them are found.
- A tag opened from the statistics now finds exactly as many images as its count, in its own prompt.

## 3.6.2
**Polish** · "Install" asks first, and after an update ForgeGen goes on where you left it

### New
- **After an update ForgeGen goes on where you left it:** the images of this session on the main screen (with the one you were looking at), a paused queue with its reason and how far the queue's run got come back when you open the new version. The queue's jobs, the prompts and the settings were kept before too. This starts with the next update: this one is installed by the version before it.

### Changed
- **"Install" asks first:** a short confirmation says that ForgeGen closes while Android replaces it and what is kept, and, while the queue works, that the running job starts again when you open the app.

## 3.6.1
**Polish** · updates ask before installing, the app looks for them once a day, and each new version gets one notification

### Changed
- **Install Updates Automatically is off on a new install:** a new version then shows as one notification and in Settings > Updates, and installs only when you tap "Install". A choice you saved before stays as it is: switch it off in Settings > Updates if you want it off.
- **One automatic check a day** instead of every 6 hours in the background plus at every start: whichever comes first that day, the app's start or the daily check on Wi-Fi, asks GitHub. Without a connection the next try waits for the next day. A version found earlier stays offered in Settings > Updates without asking again, and "Check for Updates" still asks at once.
- **One notification for each new version,** whichever check finds it.
- The settings screen and the gallery's code are split into smaller files, with notes on how they work. Nothing changes in use.

## 3.6.0-2
**Polish** · a lighter app inside: the code left over from the move to this app and from long-gone versions is out

### Changed
- **Leftovers removed:** the steps that moved your data from the old app (3.5.2-1) to this one, the database upgrades from versions this app never had, and the move of 1.0.2's "pinned" images to the favorites. Nothing changes in use, and backups from older versions still import.

## 3.6.0-1
**Polish** · the gallery index and the connection do the same work with less: fewer database reads, folder listings and requests

### Changed
- **Gallery index:** new and deleted images go straight into the index the app holds, instead of the whole index being read from the phone's database again after every new image. Large galleries gain the most.
- **Every folder is listed once a week** instead of once a day. The folders where images come and go are still listed at every update.
- **An image whose generation data cannot be read** is tried three times, then left as it is until the app starts again, instead of its folder being listed again at every update.
- **On screen with nothing to do** the app asks the server every 4 seconds instead of every 2. While generating or with jobs waiting nothing changes.

## 3.6.0
**Feature** · statistics that show where the time goes, a queue that groups jobs by model, home screen widgets and a server check on demand

### New
- **Statistics in two tabs:** Gallery adds images per month, samplers and schedulers, image sizes, steps and CFG, hires fix, VAE and text encoders, embeddings and negative tags, and What You Like: how often each model or setting ends up in your favorites. Tap a model, LoRA, tag, size or sampler to see its images in the gallery.
- **Generation history:** the app keeps a record of your jobs on the phone. The Generation tab shows the GPU time, how long a cold start, a model swap and the same model take to the first step, the speed by model and size, the swaps you make most, recent and failed jobs, and each job's phases with its VRAM. Switch it off in Settings > Features.
- **Group by Model:** when running each model's jobs together saves at least two model changes, the queue offers it with the time it saves. "Group" can be undone; "Not Now" hides it until you add a job.
- **Unload After the Queue:** the server's model leaves VRAM when your queue is done, at once or after 10 or 30 minutes, only when nobody else is generating. Off unless you choose it in Server Memory or Settings > Server.
- **Home screen widgets:** "Queue" shows the running job's progress and when the queue ends; "ForgeGen" adds the connection, today's images and GPU time, the VRAM, Pause and Generate Again. No prompts or images on the home screen.
- **Server health:** after Check Now the server page shows how often the VRAM ran short or out since Forge started, its VRAM peak, the computer's memory and processor, Forge's last errors, its launch flags and packages.

### Changed
- The queue's end time counts the model changes it will need, and each one shows on the timeline with its usual time.
- Forge's report is read only when you tap Check Now, and the last check is kept for each server; the launch flags and extensions still load by themselves.
- Backups carry the generation history, and Wipe Application Data can clear it.

## 3.5.3
**Bugfix** · loading another checkpoint no longer looks like a lost connection, and an update downloads below its notes

### Changed
- **Settings > Updates:** a new version has its own section, "New Version", below the app's version and the update settings. "Download" no longer replaces the release notes: they stay, and the download's progress slides out below them; once the file is checked it folds away and "Install" comes out.

### Fixed
- **No false "Connection lost" when the checkpoint changes:** Forge loads a new checkpoint at the start of the next job and answers nothing else meanwhile, so the app showed "Connecting…" and "Connection lost" until the model was in. Now, as long as the server still takes connections, the queue says "Loading model …" and the app stays connected; a server that is really gone (or busy for more than 5 minutes) still counts as lost.

## 3.5.2-2
**Polish** · "debug" is gone from the app's package name too, so this version is a new app next to the old one

### Changed
- **A new app:** ForgeGen is now io.github.xplod24.forgegen (was io.github.xplod24.forgegen.debug), so Android installs it next to the old app instead of updating it. The old app (3.5.2-1) guides the move in Settings > Updates: export there, install this app, import the file here (Settings > Backup & Data > Import Settings), then uninstall the old app. Your settings, presets, server profiles, wildcards, gallery favorites and queue come along; the gallery asks for its key again.
- This app is signed with ForgeGen's own key alone: the key shared in the source code, which signed the old app up to 3.5.0, has no say in it.

## 3.5.2-1
**Feature** · the backup now carries your favorites and queue, ready for the app without "debug" in its package name

### New
- **Favorites and queue in the backup:** Export Settings also saves the gallery favorites and the queue, and Import Settings adds them. Imported jobs wait in a paused queue until you resume it.
- **Moving to the new app:** the next version, 3.5.2-2, drops "debug" from the app's package name, so Android installs it as a new app next to this one. When it arrives, Settings > Updates shows the four steps instead of installing it: export, install the new app, import there, uninstall this one. Nothing is lost on the way.

### Changed
- The file in each release is now ForgeGen.apk (was app-debug.apk).

## 3.5.2
**Polish** · the version number no longer says "DEBUG"

### Changed
- The version shown in the app (Settings > Updates, the start screen) no longer ends in "-DEBUG": the app from GitHub is a finished build, optimized and signed with ForgeGen's own key. Only builds made from the source code for development still say "DEBUG", as they really are debuggable.

## 3.5.1
**Polish** · updates are signed with ForgeGen's own key, so only its author can publish one

### Changed
- ForgeGen is now signed with its own key instead of the one shared in its source code, which anyone could use to sign an app your phone would take as an update. This update installs as usual and keeps all your data; from now on the phone accepts only updates signed with the new key.
- A build of your own from the source code installs over the app from GitHub only when it is signed with the same key (see README).

## 3.5.0
**Feature** · the gallery asks for your server's key instead of using one built into the app, and the progress shows as a Live Update on every Android 16 phone

### New
- **Gallery key:** when Infinite Image Browsing on your server is locked with a secret key (IIB_SECRET_KEY), the gallery says so and asks for it once: type it and tap Unlock. The phone keeps only a fingerprint of the key, for that server, never the key itself, and backups leave it out. Settings > Server > Gallery Key changes or removes it. A server without a key needs nothing. When Forge has a login and the extension has no key, the gallery tells you to set one on the server first.
- **Live Updates on every Android 16 phone:** "Show Progress in Now Bar" is now "Show Progress as Live Update" and works on any phone with Android 16 or newer, not only on Samsung phones. The progress shows as a chip in the status bar and stays expanded on the lock screen; Samsung phones still show it in the Now Bar. An update's download shows the same way.
- **Did it work:** the Live Update checklist in Settings > Notifications now tells whether your phone really showed the last job's progress as a Live Update, since some phones add rules of their own.

### Changed
- The gallery no longer sends a fixed key built into the app. If it asks for a key after this update, enter your server's IIB_SECRET_KEY (it is in the .env file in the extension's folder).
- Each release on GitHub also has mapping.zip, which turns the line numbers in a crash log back into the code's, for bug reports.

## 3.4.2
**Polish** · ForgeGen is free software under the GNU GPL, and Settings > Updates shows its license

### New
- **License:** ForgeGen is now free software under the GNU General Public License, version 3 or later. You may use, change and share it, as long as what you share stays under the same license with its source code. Settings > Updates > License shows the notice, the whole license (also offline) and a link to the source code.

## 3.4.1
**Polish** · the app is about 6.5 MB instead of 52 MB

### Changed
- **A much smaller app:** the APK on GitHub is now shrunk and its code optimized when it is built. It is about 6.5 MB instead of 52 MB, so an update downloads in seconds. It works as before and updates the installed app as usual.

## 3.4.0
**Feature** · switch features off in the new Settings > Features, a faster app that asks the server less, and a choice of image cache size

### New
- **Settings > Features:** one page with a switch for each feature: Tag Suggestions (with the tag list), Server Styles, Embeddings, LoRA Details, Model and LoRA Pictures, Live Preview, Memory Meters, Folder Covers, Check Favorites, Image Jobs and Other Jobs on the Server. A feature switched off leaves the screen and the app stops asking the server for its data. For example, LoRA Details off skips the LoRAs' training data, which is megabytes with many LoRAs. Switched on again, its data loads at once. Everything is on as before, except Server Styles, which stays off until you turn it on.
- **Memory Meters off:** the top bar shows a memory icon instead. It opens the Server Memory panel (Unload Model, Restart Forge), which reads the server's memory when it opens.
- **Image cache size:** Settings > Backup & Data > Image Cache keeps up to 512 MB, 1 GB or 2.5 GB (as before) of thumbnails and images on the phone and shows how much it holds now. Clear Image Cache frees the space. A new size applies after the app restarts.

### Changed
- **Faster app:** the APK on GitHub is no longer built in debug mode. Android can now compile it ahead and use its startup profile, so scrolling, typing and starting are smoother. It is also smaller (about 52 MB instead of 71 MB). It is still the same app and updates as before.
- **Typing a prompt** no longer redraws the rest of the main screen with every character.
- **Live preview:** it is downloaded only while the main screen shows it, not in the gallery, the queue or the settings.
- **In the background** the app asks the server for the progress every 2 seconds instead of every second. It reads the server's memory only while the meters can be seen.
- **Short Wi-Fi drops:** the LoRAs' training data is downloaded again only when the LoRAs changed.
- **Model and LoRA pictures:** which ones have no picture is remembered across starts, so the LoRA list does not ask the server again for each of them.
- **Gallery index:** it follows new images at once only while the gallery is open or all new images are saved to the phone. The gallery catches up when you open it, so a long queue no longer lists the gallery on the server after every batch.
- **Start:** the app no longer waits for the gallery index (All Images shows placeholders until it is read). An index update that finds nothing new no longer reads the whole index again. Folder counts and the search lists are worked out only while the gallery is open.
- Tag Suggestions and Server Styles moved from Settings > Appearance to Settings > Features.

### Fixed
- Server Styles no longer turns itself off each time the app starts.
- A paused queue could, rarely, still send one job at the moment its jobs came back with Undo.

## 3.3.0
**Feature** · the queue knows when the server does other jobs first, Skip Image, a server page and Restart Forge

### New
- **Other jobs on the server first:** each job now goes to the server with an id of its own, so the app can ask Forge about it. When Forge does jobs from its web UI (or from another app) before yours, the queue and the strip above the generate bar say how many go first. Their progress no longer shows as your job's. This needs Forge's web UI (not `--nowebui`) without a login; otherwise the progress works as before.
- **Skip Image:** in a job of more than one image, Skip Image drops the image being made and the job goes on with the next one. It is on the running job in the queue and in the ⋮ menu of the main screen.
- **Server page:** Settings > Server now also shows Forge's version, GPU and system, and its extensions (the ones the app uses first: the gallery, tag suggestions, Restore Last). Share Server Report sends Forge's own report as a file, for example for a bug report.
- **Restart Forge:** in Settings > Server and in the Server Memory panel. The top bar counts the time while Forge restarts, the app waits for it up to 3 minutes, and the queue goes on when it is back. Forge must be started with `--api-server-stop` and by webui.bat or webui.sh; otherwise the button is greyed out or the app says why.

## 3.2.0
**Feature** · the gallery can delete, move and copy images on the server, folders show their newest images, and statistics

### New
- **Delete from the server:** select images, then More (⋮) > Delete from Server, or tap the bin in the full-screen viewer. The images leave the gallery at once, and **Undo** at the bottom brings them back for about 6 seconds. After that the server deletes them together with their .txt files, and they leave the favorites too.
- **Move and copy to a folder:** More > Move to Folder or Copy to Folder shows the gallery's folders with their covers and numbers of images. Open a folder, then tap Move Here or Copy Here. New Folder makes a folder where you are, and the folder used last is offered first. Moved images keep their generation data in the search and stay favorites. An image whose name is already taken in that folder stays where it is, because the server would replace the other file.
- Deleting, moving and copying need Infinite Image Browsing to allow changes. When the server's IIB may only read (`IIB_ACCESS_CONTROL_PERMISSION=read-only`), they are greyed out and the menu says why.
- **Download as ZIP:** More > Download as ZIP packs the selected images into one file in Downloads, or in the app's private folder with "Save to Phone Privately". The phone makes it, so the server writes nothing.
- **Folder covers:** in the Gallery tab each folder shows its four newest images and how many images it holds.
- **Favorites gone from the server:** the Favorites tab says when favorites are no longer on the server, and Remove takes them out.
- **Random in All Images:** choose Newest First or Random at the top of the tab. Tap Shuffle Again for another order.
- **Statistics:** the chart button in All Images (or Gallery Settings > Statistics) shows how many images the gallery has, how many came this month and how much room they take. It also shows images per day over the last 17 weeks and the models, LoRAs and tags used most. It is worked out on the phone from the gallery index.

### Changed
- The selection bar keeps Select All, Add to Favorites and Share. Save to Phone and Upscale or Vary moved into its More menu.
- The gallery index now keeps each file's size, for the statistics. The first indexing after the update lists every folder once to fill the sizes in.

## 3.1.0
**Feature** · LoRAs tell which model they were made for and their trigger words, embeddings get their own list, and the server's styles can be used

### New
- **Which model a LoRA was made for:** the LoRA list shows a badge with the model each LoRA was trained for (SD 1.5, SDXL, FLUX...), read from the LoRA's own file. When the checkpoint's type is set in its model settings, the list opens on the LoRAs that fit it ("Fits SDXL"), with "All" and "In use" next to it; the ones made for another model are listed apart, in orange. With the type on Auto nothing is hidden. Forge itself cannot tell this, so a LoRA whose file says nothing has no badge.
- **Trigger words:** under each LoRA in the LORAS card are the three words used most in its training, usually the ones that trigger it. Tap one to add it to the prompt; a tick marks those already there. A LoRA made for another model shows a warning there instead of failing quietly.
- **LoRA details:** tap a LoRA's name in the card to see its model, the resolution and epochs it was trained with and its most used training words, each with how often it was used. "Add All to Prompt" adds the missing ones.
- **Embeddings:** the LoRA list has a second tab with the server's embeddings (Textual Inversion). Each has Prompt and Negative to add it to either prompt, and says where it is used already. The ones loaded for the current model come first; those the server skipped as made for another model are greyed out. Refresh asks the server to look for new files.
- **Embeddings while typing:** the suggestion strip above the keyboard shows up to three embeddings starting with what you type, before the tags, marked "embedding".
- **Server styles** (off by default, turn on in Settings > Appearance > Server Styles): a Styles row in the PROMPT card chooses from the styles saved on the server (styles.csv). The server adds the chosen ones to every job, so the prompt stays as you wrote it, and they are kept with presets. "Paste into Prompt" writes them into the prompts instead, as the web UI does. Taking a prompt from an image (Restore Last, or an image picked in the gallery) clears the chosen styles, as that prompt already has them.

### Changed
- The LoRA list is a new sheet with a search field, the model badges and the embeddings tab. Its Refresh reads the list and each LoRA's training details again.

## 3.0.1
**Bugfix** · hires fix's latent upscalers are back, VAE lists can be refreshed, and more model and LoRA pictures show

### New
- **Refresh in the VAE and text encoder lists** (model settings): the server looks for new VAE files and the lists are read again. Forge itself adds new files to these lists after Refresh in its web UI or a restart; the app then shows them without reconnecting.

### Fixed
- **Hires fix's latent upscalers:** the Upscaler list now starts with Latent, Latent (antialiased), Latent (bicubic), Latent (bicubic antialiased), Latent (nearest) and Latent (nearest-exact), as in the web UI. Before, after picking another upscaler there was no way back to Latent. "Upscale Selected" in the gallery lists them too.
- **Model and LoRA pictures:** a picture saved next to the file as .png, .jpg, .jpeg or .webp (with or without ".preview") now shows in the model and LoRA lists. Before, only `<name>.preview.png` did. The app remembers which picture a model has, and that it has none, so the lists do not ask the server again; refreshing the model or LoRA list asks anew.

## 3.0.0-4
**Bugfix** · a lighter top bar on the main screen, and unloading the model shows what it freed

### Changed
- **New top bar on the main screen:** a rounded bar like the ones on the other screens. "ForgeGen" and the connection are on the left (tap them for the server dialog, as before), and next to them two small meters show the server's VRAM and RAM. A meter turns orange when that memory is almost full.
- **Server Memory panel:** tap the meters to see the VRAM and RAM in full and to unload the model. It replaces the chip icon in the top bar and its confirmation dialog.
- The notes of every update now say what kind of update it is (Bugfix, Polish, Feature or Overhaul) and list what is new, changed and fixed. The update card in Settings > Updates shows them the same way.

### Fixed
- After Unload Model the memory shows the drop right away. It used to take up to 10 seconds.
- Unloading now says what it frees: on Forge Neo the model leaves RAM as well as VRAM, and the next image loads it again. The old dialog spoke only of VRAM.

## 3.0.0-3
- **Fixed the update loop:** after the download the "Install Update" button came back, and each tap started the install again while ForgeGen was still open, so it never finished. Updating is now two steps in Settings > Updates: **Download** fetches the update and checks it against the release, then the card shows "Update Ready" with **Install**. Install sends ForgeGen to the background so Android can replace it, and while it installs there is no button to tap again. If Android wants a confirmation, "Confirm Install" opens it; if the install fails, Install can be tapped again without downloading anew.
- A downloaded update stays ready after the app is closed. When the queue is working, Install asks first, because installing stops the queue (its jobs are kept).

## 3.0.0-2
- **Update notes read properly:** the "Update Available" card in Settings > Updates now shows the release notes like the What's New notes, with **bold** text and proper list items instead of stray `**` marks. "Show All" opens every note of the update.

## 3.0.0-1
- **Queue as a timeline:** next to each job is the time it should start, the running job shows its progress and when it will be done, and "All done" at the end says when the whole queue should finish. Jobs set aside after an error are listed below, each with Retry, and "Remove All" clears them. Tap a job for its whole prompt and settings and for Duplicate, Edit and Remove; drag its handle to move it. The "Starts now" chip sets the start time ("Start at"), and while the queue waits for it, starts it now or changes the time.
- **Queue status above the Add to Queue button:** a paused queue, the server running out of memory, jobs set aside and a scheduled start now show in a small strip right above the generate bar, with Resume, Retry or Start Now. Tap it to open the queue. While the queue is paused, the queue button turns red with a pause sign. The red cards at the top of the main screen are gone.
- **Floating top bars:** the queue, presets, wildcards and gallery have a rounded bar floating at the top, like the generate bar at the bottom. In the gallery's selection mode it turns blue.

## 3.0.0
### New main screen
- **Cards, like the settings:** under the image preview the main screen now has three cards, PROMPT, GENERATION and LORAS, with rows you tap. The generation settings are no longer hidden in a drawer at the bottom.
- **Prompt:** under the positive prompt are its token count, Undo, Redo, Copy and Clear. The negative prompt is a row that opens when you tap it. "Recent" above the card lists your last prompts.
- **Generation:** Model (tap it to pick another), Sampling (sampler, schedule, steps, CFG, clip skip), Size & Batch (aspect ratios, width, height, batch count and size, seed) and Hires fix with a switch. A closed row shows how it is set; rows you leave open stay open next time.
- The aspect-ratio chips follow the model: around 1024×1024 for SDXL and FLUX, around 512×512 for SD. 4:3 and 3:4 are now really 4:3 (768×576).
- **LoRAs:** the ones in use, each with its strength slider; "Add" is above the card.
- **Generate bar:** fixed at the bottom: the queue, Stop while generating, Add to Queue (it fills as the image progresses and shows the time left) and ⋯ with Presets, Restore Last, Reset to Defaults, Save on Server and Save to Phone. It steps aside while you type.
- "Check Checkpoints" and "Check Loras" are now the refresh button in the model and LoRA lists.
- The "Expand Bottom Drawer by Default" setting is gone with the drawer.
- Buttons, switches, chips and dialogs across the app use the app's blues and greys instead of Material's default purple.

### Model settings
- **Checkpoint type:** tap the layers button next to the model and tell the app what the checkpoint is: SD, SDXL or FLUX. Auto, the default, works as before.
- **SD:** pick its VAE from your server's list, or keep the one built into the checkpoint.
- **FLUX:** pick its VAE and text encoders (for example ae, clip_l and t5xxl). The app sends them with every job, together with FLUX's distilled CFG, which you set in Sampling.
- On A1111 servers only the VAE of SD models is sent.
- **Model defaults (optional):** "Save Current Settings" keeps the size, steps, CFG, sampler, schedule and clip skip as the model's defaults. With "Use Model Defaults" on, they are set whenever you pick that model.
- Images made with FLUX keep their distilled CFG when they are made again from the gallery.

### Variance on Seed
- Select images in the gallery, tap Upscale and switch to the new "Variance on Seed" tab. Each image is made again with its own seed while the weights of its LoRAs (± a range, in steps you choose), the CFG and the steps vary. Every combination is one job, up to 100 jobs; the image itself is not made again. In the queue each job says what it changes.

### What's New
- After an update a half-transparent bar floats at the top of the app for 30 seconds instead of these notes opening by themselves. Tap Show to read them.

## 2.4.2
### Tag suggestions
- **Tags above the keyboard:** while you type a tag in a prompt, a strip right above the keyboard suggests Danbooru tags: first those starting with what you typed, then those with a later word starting with it (`hair` gives `long hair`), then aliases (`blond` finds `blonde hair`), each most used first. A chip shows the tag's category as a coloured dot, its name and how many Danbooru posts use it. Tap it to put the tag in place of what you typed, followed by ", ".
- Tags are written the way Forge reads them, following your server's tagcomplete settings: spaces instead of underscores (emoticons like `^_^` stay) and escaped brackets (`chen \(touhou\)`).
- **Wildcards and LoRAs** are suggested the same way after `__` and `<lora:`.
- The tag list is the one the tagcomplete extension on your server uses, downloaded once and kept on the phone, so it also works offline. It is downloaded again after a week, when the server switches to another tag file, or when you tap Settings > Appearance > Tag List.
- With little room above the keyboard, the image preview and then the top bar step aside while you type. With the least room only the strip stays, showing the end of your text, and the status bar hides until you are done.
- Autocorrect is off in the prompt fields, so the keyboard no longer changes tags like `1girl`.
- Switch it off in Settings > Appearance > Tag Suggestions.

## 2.4.1
- **Fixed "The server returned HTTP 500" with hires fix:** Forge's API fails the hires pass unless the request names its text encoder/VAE choice, so "Upscale" from the gallery and hires fix on the main screen stopped with this error. The app now sends Forge's "Use same choices", also for jobs already waiting in the queue.
- Server errors now say what went wrong: the pause card and the notification show the server's own message after "The server returned HTTP 500." (for example "RuntimeError: ..."). Expand the notification to read all of it.

## 2.4.0
### Gallery
- **Upscale Selected:** select images in the gallery and tap Upscale (or Upscale in the image viewer). Each image is made again with its own seed and settings plus hires fix, one job after another in the queue, and the results appear in the gallery. Choose ×1.5 to ×3, the upscaler (your hires fix one by default) and the denoising. Images already that large, without generation data, or made with a model the server does not have are left out, and the dialog says why.
- **More Like This:** in the image viewer. "Similar" keeps the image's seed and mixes in the variation seeds next to it: the same composition with small changes. "Neighbouring Seeds" uses the seeds next to it. 2 to 20 images, seeds within ±10.
- Jobs made from gallery images say what they are in the queue ("Upscale ×2", "More Like This · 1234567 +1").

## 2.3.0-3
- **New start animation:** the sparks of the hammer's strike snake down both sides of the anvil and light up as "ForgeGen" under it, then leave together with the anvil. Their routes are a little different at every start.
- The start screen now stays at least 1.3 seconds so the word has time to form.
- **Updates:** "Install Update" keeps ForgeGen open. The download goes on in the background, with its progress in Settings > Updates, the notifications and the Now Bar.

## 2.3.0-2
- **Queue:** a queue that is waiting keeps ForgeGen running in the background with its notification, like a queue at work. Before its first job, a queue waiting for the server (unreachable when the app started) or for its "Start at" time had no such protection, so the phone could freeze or close the app and the queue did not start until you opened it again.
- **Queue:** "Clear" (or removing the last waiting job) on a paused queue now ends the pause, so the next new job runs without "Resume" instead of waiting under the old reason. "Undo" brings the jobs back paused, as they were.

## 2.3.0-1
- Settings: the empty band between the top bar and "Settings" is gone.
- **Updates download in the background:** after "Install Update" the app steps aside and the download goes on with the app closed or the screen locked (it used to stop). The progress is in the notifications, in the Now Bar on Samsung phones with "Show Progress in Now Bar" on, and in Settings > Updates. The full-screen download window is gone.

## 2.3.0
### New settings screen
- **Categories:** the settings open on your server (address, connection, profiles) and seven categories, each with a line on how it is set: Appearance, Notifications, Queue & Background, Privacy & Security, Updates and Backup & Data. Tap one to open its page; Back returns.
- **Search:** type in "Search settings" to find any setting and change it right there in the results.
- **Cleaner look:** settings sit in rounded cards with coloured category icons, in the style of the rest of the app.
- **Server page:** the connection status with Retry, the address, profiles, timeout and diagnostics in one place (they were small chips before).
- Settings moved to where you would look for them: "Keep Screen On" is in Queue & Background; the out-of-memory logs and "Wipe Application Data" are in Backup & Data.
- "Show Progress in Now Bar" is no longer marked "Work in Progress".

## 2.2.0
### Gallery
- **Tabs:** Gallery | Favorites | All Images (newest first). Your favorites and all your images are one tap (or a swipe) away from any folder; the Favorites and All Images folders inside the gallery are gone.
- **Each tab remembers where you were:** how far it was scrolled, and in the Gallery tab, each folder's place. The gallery opens on the tab you used last, in the folder you had open. "Select Image" (picking an image's prompt) opens on All Images.
- **The gallery stays in its folder:** the path bar starts at "Gallery", and the server's folders above it (like "outputs") can no longer be opened.
- The search works in every tab: in Gallery and All Images it looks through the whole gallery, in Favorites through your favorites.
- Back first clears an active search, then goes up one folder in the Gallery tab.

## 2.1.0
### Gallery
- **Infinite Image Browsing is required:** the gallery shows your Forge server's images through this extension. The app now looks for it when it connects. On a server without it, the gallery says what is missing, with a link to the extension and "Check Again", instead of an empty or broken screen.
- **No more folder settings:** the gallery finds its folder on its own (from Forge's settings, read through the extension). "Server Base Path", "Gallery Server Path" and "Auto-Config Gallery Path" are gone.
- **The index updates itself:** after connecting, when the gallery opens or is refreshed, and a moment after the app made new images. The Sync button, its window and its notification are gone; a thin bar under the path shows when the index is being updated.
- **All Images** always shows every image of the gallery, newest first, whatever the sort order. Images whose generation data could not be read are shown too, and their data is read again later.
- **Layouts:** a new button (where Sync was) switches between a grid of 2, 3, 4 or 5 columns and a small, medium or large list. The list shows each image's name, prompt and date, with buttons to star and share it.
- **Pinch to Zoom** can be switched off in the gallery settings (it also applies to the main screen's image viewer).
- The sort, search and settings panels now slide away when closed (they used to vanish at once), switch smoothly from one to another, and close with a tap outside them or with Back.

## 2.0.3
- A test release for the automatic updates of 2.0.2: nothing else changed.

## 2.0.2
- **Updates install themselves:** every 6 hours, on Wi-Fi, the app looks for a new release on GitHub, also while it is closed, and installs it in the background (on Android 12 and newer without asking, where the phone allows it). Never while the queue works or while you are using the app; a notification says when an update was installed. The first time, or on some phones, Android still asks for a confirmation: a notification leads to it.
- "Install Updates Automatically" in App Updates turns this off; you then only get a notification about a new version.
- The app also looks for updates at every start (at most every 15 minutes) instead of once a day, and "Install Update" in the app installs without the extra installer screen where the phone allows it.

## 2.0.1
- Fixed: the app closed right after the start animation (when the main screen was about to open).

## 2.0.0
### Faster and lighter
- **A new start:** the hammer strikes the anvil and the main screen opens from the middle, in under a second. The app no longer plays a 3-second intro and no longer waits for the server before showing the main screen.
- **Less work in the background:** the server is asked every 2 s while the app is on screen (every second while generating), and not at all in the background when nothing runs. The prompt and the sliders are saved when you pause, not on every keystroke.
- **Less memory for big images:** images are written to the phone while they arrive from the server, the live preview is decoded once at the size of its box, and the session keeps the latest 100 images.
- **Gallery:** the index stays in memory without the prompts (a prompt search asks the database), and the grid scrolls more smoothly.
- **Models and LoRAs** are picked in a sheet with a search field; long lists no longer load every preview at once.

### Connection
- The top bar shows "Connecting... 0:42" while the app looks for your server. After a minute without an answer it stops asking and shows "No connection to the server" with the address, your saved server profiles, a Test button and Retry. Close it to keep working without the server; "Offline" in the top bar opens it again.
- A new minute of tries starts when you come back to the app, when the phone's network comes back, or when you queue a job. A queue that is running never gives up.
- Tap the connection status in the top bar for quick server settings.

### New
- **Undo** after removing a job or clearing the queue.
- **Duplicate** a job (with the same seed or a new one), and **drag** jobs to reorder the queue.
- **Swap** width and height with one tap.
- **Vibration** when a batch finishes while the app is open ("Vibrate on Batch Finish" in Push Notifications).
- **Zoom** in the image viewer: pinch, or double tap.
- **Select** several gallery images with a long press, then save, share or add them to the favorites at once.
- **Shortcuts** on the app icon (long press): Generate Again, Queue, Gallery.
- **Quick Settings tile** with the queue's progress; tap it to pause or resume the queue.
- **Share text** to ForgeGen to use it as the prompt.
- **Backup** in the settings: export and import your settings, presets, server profiles and wildcards.

## 1.6.2
- The app no longer checks prompts itself: your server alone decides what it generates. A prompt it refuses (HTTP 403) is set aside in the queue with "The prompt does not comply with the server's rules." and the server's reason; the other jobs go on.

## 1.6.1
- Civitai sync is gone: model names and previews come from your server alone. Picking a LoRA adds it to the prompt at once (without the trigger-word dialog). The Civitai settings, notifications and the NSFW / "Real person" labels are gone too, and the stored Civitai data is removed from the phone.
- The live preview on the main screen stays blurred until you tap the eye.

## 1.6.0
- **Your server decides what it generates.** The content modes (SFW, NSFW, Unrestricted) are gone, with the blurred images and hidden tags. Prompts go to the server as you write them; a prompt-checking extension on the server can refuse them.
- When the server refuses a prompt (HTTP 403), the app says "The prompt does not comply with the server's rules.", with the server's reason when it gives one. Only that job fails: it is set aside in the queue, and the other jobs go on.
- The app still checks two things before sending, in the same way: sexual content with a minor, and nudity with the LoRA of a real person are never sent.
- Sharing works again in every case; the Privacy settings (hidden prompts in notifications, Recents, screenshots, saving privately, sharing without generation data) stay as they were.
- Civitai previews show the model's first sample image again (never one Civitai itself blocks, nor one it marks as showing a minor above PG); the NSFW and "Real person" labels stay.
- The live preview on the main screen is blurred until you tap the eye, as before 1.3.0.

## 1.5.0
- **Start the queue at a set time:** the clock button in the queue picks a time of day (today, or tomorrow when that time has passed). Until then nothing is sent, also jobs added later; a card on the main screen and in the queue shows when the queue starts, with Start Now and Change. The phone may sleep meanwhile; an alarm wakes it at that time (Android may deliver it a few minutes late to save battery). "Keep Screen On" does not keep the screen on while the queue only waits.
- **When the queue ends:** after the first finished job the app knows how fast your server is, for each model, and the queue shows when it will be done ("Ends around 03:40, 2 h 15 min left"), or how long it will run after its set start.
- "Show Progress in Now Bar" is marked as work in progress: Samsung shows it only with a developer option for now.

## 1.4.1
- Now Bar: the progress notification may always be shown in full on the lock screen (it shows only the image number and the progress, never the prompt), as Samsung requires.
- Under "Show Progress in Now Bar" a checklist shows what the Now Bar needs: whether notifications and live notifications are allowed, and what Samsung needs besides that and the app cannot check ("Live notifications for all apps" in the developer options, and notifications with their content on the lock screen). Buttons open the right settings pages.

## 1.4.0
- The settings show the app version under App Updates.
- A hidden debug mode for maintaining the app, locked with a password. It shows the app's state and offers developer tools: editing all settings as text, HTTP logging, test notifications, saving the full log, and more. It stays hidden during normal use.

## 1.3.2
- The rules that apply in every content mode (no sexual content with a minor, no nudity with the LoRA of a real person, no Civitai preview of a minor above PG) are now kept together in one place in the code, so they are easier to maintain and to extend where a country requires more. Nothing changes in how the app works.

## 1.3.1
- Turning on **Unrestricted** now shows a clear warning: you alone are responsible for what you generate and for following the law where you live, as some content can be a criminal offence. It needs a ticked box to confirm.
- Unrestricted is one-way: once on, it cannot be turned off in the settings. Only wiping "App Settings & State" in the Danger Zone brings back SFW.
- In Unrestricted, images cannot be shared from the app: the share buttons are gone.

## 1.3.0
- New **Content Mode** in the new Content & Privacy section of the settings. It is your choice; the app starts in SFW:
  - **SFW**: prompts with nudity, sex or other adult tags are not sent, such tags are hidden in the tag editor and in texts, and every image is blurred until you tap "Show image" (a safe prompt does not guarantee a safe image).
  - **NSFW**: adult content is allowed. Only extreme tags (non-consent, gore, bestiality and the like) are not sent, and images made with them are blurred.
  - **Unrestricted**: nothing is blocked or blurred.
  - Switching to NSFW or Unrestricted asks you to confirm that you are 18 or older.
- In every mode, also Unrestricted, two things are never sent: sexual content with a minor, and nudity or sex with the LoRA of a real person. An image whose prompt has sexual content with a minor stays blurred and cannot be shown.
- A refused prompt is not queued; a message names the tags that stopped it. Wildcards are checked after they are filled in.
- Civitai: previews follow the content mode, using Civitai's own rating of each image (SFW shows safe previews only, and blurs previews of unknown rating). Models Civitai marks as NSFW or as a real person get a label. The sync uses civitai.com in SFW and civitai.red in the other modes.
- The next Civitai sync downloads the data of the models synced before once more, to get the ratings. If it fails, what was stored before is kept.
- **Hide Prompts in Notifications** (on by default): "Batch Completed" notifications no longer show the prompt, and they never show it on the lock screen.
- **Hide App in Recents**: the recent apps screen shows no picture of the app (Android 13 and newer; always on with the App Lock).
- **Block Screenshots**: no screenshots or screen recordings of the app.
- **Save to Phone Privately**: saved images go to the app's own folder instead of the phone's gallery, so gallery apps and their cloud backup do not see them.
- **Share Without Generation Data**: shared images leave without their prompt, seed and model.
- The out-of-memory report no longer includes the content of requests to the server, which could hold prompts.
- Two quick taps on Generate with different prompts now always queue both jobs in order, each with its own prompt.

## 1.2.1
- Version number only: the app is the same as 1.2.0.

## 1.2.0
- New "Show Progress in Now Bar" option in the Push Notifications settings, for Samsung phones with One UI 8 or newer: the generation progress appears in the pill at the bottom of the lock screen and as a short percentage in the status bar. It stays off until you turn it on, and it is greyed out on other phones. While it is on, the progress notification cannot be swiped away during a generation.
- If the system does not allow ForgeGen to show live notifications, the settings say so and open the right system page.

## 1.1.5
- Overnight Batch Mode now tells the truth: a failed job is set aside in the queue with its reason (retry or remove it there, or from the card on the main screen) and the queue goes on. At the end a notification says how many jobs were done and how many failed. Failed jobs used to disappear silently, followed by "Queue Completed".
- In Overnight Batch Mode a lost connection is retried until the server is back, instead of stopping after three tries.
- Long queues keep running with the screen off: the phone is kept awake for as long as the queue works (it used to be only the first 10 minutes), and on Android 15 and newer the queue is no longer stopped after 6 hours a day.
- "Run in Background" is removed: the app works in the background only while the queue does.
- "Keep Screen On" keeps the screen on only while images are being generated, not whenever the app is open.
- "Show Active Tags UI" now works: turning it off hides the "Edit Tags" row under the prompts.
- Theme: choose System default, Light or Dark. The start screen uses the chosen theme from the first frame. A theme chosen before is kept.
- "Remove Battery Restrictions" opens the system dialog for ForgeGen directly instead of the list of all apps.
- Clearer descriptions in the settings; "Background Service & Advanced" is now "Background & Overnight".

## 1.1.4-1
- "Sync Models Now" works only while the app is connected to the Forge server; otherwise it is greyed out. If the connection is lost during a sync, the sync stops, and the models synchronized until then are kept.
- Version numbers can now carry a micro-patch number, like this one. The updater of 1.1.4 does not recognize it, so this version has to be installed from the release page once; later updates are offered in the app again.

## 1.1.4
- The start screen says "Ready" only when everything is ready to work: settings, wildcards, the saved queue, the gallery favorites and index, and the server with its model, sampler and LoRA lists. It shows each step on the way. If the server cannot be reached, the app still opens, and the start screen says "Server not reachable" instead of "Ready".
- Civitai sync starts only while the Forge server answers with status 200. Otherwise it stops at once and says why: the server is unreachable, or which status it answered with.
- New "Save Logs on Out of Memory" option in the new Permissions section of the settings: when the app or the server runs out of memory, the app saves a report with its log to Downloads (ForgeGen-OOM-date.txt). It stays off until you turn it on, and Android needs no storage permission for it.

## 1.1.3
- Generated images are read from the server's answer one at a time and written straight to storage, so a big batch needs about a third of the memory it used to (8 large images: 28 MB instead of 96 MB) and no longer risks closing the app. If a batch is still too large, the queue pauses with an explanation.
- The live preview is only downloaded while the app is on screen, which saves data and battery during long runs in the background.
- The server's memory statistics are asked for every 5 seconds instead of every second.
- The background service no longer wakes up every second while nothing changes.

## 1.1.2
- When the connection to the server drops, the job stays in the queue and is sent again once the server is back; the queue continues by itself (up to three times per job, then it waits for you to resume it). The job used to be lost, and in overnight mode the whole queue was thrown away within seconds.
- No job is sent while the server is unreachable: queued jobs wait for the connection.
- During an outage the status says "Connection lost, waiting for the server..." instead of the last percentage, and "Connection lost" appears at once instead of after several minutes.
- A job whose answer was lost with the connection no longer holds up the queue for up to two hours: once the server is back and idle, it is sent again after 10 seconds.
- A server behind a proxy that answers with an error counts as unreachable.
- Repeated connection alerts update the notification quietly instead of sounding each time.

## 1.1.1
- The queue sends jobs strictly one after another, and a queued job starts right away. While idle the queue no longer checks for work twice a second, which saves battery.
- When the connection dropped during a generation, the same job could be sent to the server again, up to four times. Each job is now sent once.
- The running job shows as generating and can no longer be removed or overtaken; "Clear" keeps it, since the server is already working on it.
- An older saved queue can no longer overwrite a newer one (finished jobs could come back after a restart), and a job added while the app starts is no longer lost.
- An unexpected error pauses the queue with its reason instead of stopping it until the app restarts.

## 1.1.0
- After an update the app shows what is new in a "What's New" window (this list).
- The gallery grid shows small thumbnails made by the server instead of downloading every full-size image, so it loads much faster and uses a fraction of the data.
- The full-screen viewer shows the thumbnail at once while the full image loads, and loads the next and previous images in advance.
- The gallery index updates itself when you open the gallery: the server reads the generation data and sends only the text, a hundred images at a time, instead of the app downloading every image. Deleted images are removed from the index.
- Search and filters now cover the whole gallery, not only the open folder, and the new "All Images" view lists every image, newest first. "Newest First" and "Oldest First" sort by date.
- New "Save to Phone Automatically" option in the gallery settings: off, favorites, or all new images (on Wi-Fi). Saved images go to Pictures/ForgeGen, the ForgeGen album of the phone's gallery.
- Pinned images are now favorites: one list of bookmarks instead of two.
- Sharing an image no longer leaves a copy in Pictures/ForgeGen_Shared.
- Fixed: the app could close when the connection dropped while indexing the gallery; cancelling indexing reported success; favorites without a date did not load; a slow folder could replace the one opened after it; Back from "Pinned" left the gallery; generated images kept filling the phone's storage; multi-line negative prompts were cut to their first line.
- "Show Grid After Batch" moved to Settings > Appearance & UI.

## 1.0.2
- Unlocking the app no longer restarts it: it returns to the screen you left, with everything as it was.
- Turning the app lock or biometric unlock on or off, and wiping app data, now ask for the phone's PIN, pattern, password or biometrics first.
- Removing the phone's screen lock no longer locks you out of the app.
- Rotating the screen no longer locks the app.
- With the app lock on, the Recents screen no longer shows a preview of the app (Android 13+).
- The "Use Native Security" switch is now called "App Lock".

## 1.0.1
- The "Recovering prompt", "Civitai Sync" and "Server not found" overlays now fade out the same way they fade in (they used to vanish instantly), and the background blur fades with them.
- The start animation begins right away instead of waiting for the app to initialise, and it no longer redraws the whole start screen on every frame.

## 1.0.0
- Versions are numbered now (major.minor.patch) and released as v1.0.0, v1.0.1, …; the start screen shows the version.
- Update messages show version names instead of build numbers.
- If you have build-1034 or older, install this version once by hand from GitHub (it keeps your data); later versions update from the app.

## build-1034
- A failed or out-of-memory generation now shows an alert, and the progress notification no longer freezes on the last percentage when the queue pauses.
- Reopening the app from the notification no longer shows empty model lists and a broken gallery.
- "Exit App" in the notification works even when the app screen is closed.
- A failed last job is no longer reported as "Queue Completed", and a single job gives one notification instead of two.
- Generation progress is silent (it made a sound at every start); errors have their own "Errors" channel.
- Swiping the app away from Recents no longer stops a running queue or the "Run in Background" service.
- "Notify during Civitai Sync" and "Auto-Dismiss" now work (the switches did nothing), and a sync with failed models is no longer reported as successful.
- Notifications posted before the first generation (e.g. gallery indexing in the background) are no longer lost; indexing ends with an "Indexed" notification.
- Model lists reload after switching between two reachable servers and after the server comes back online.
- The progress notification shows the ETA, and the notification mode descriptions match what is shown.

## build-1033
- New package name (io.github.xplod24.forgegen), so this build installs next to older ForgeGen builds instead of failing with a package conflict. It starts with fresh settings; the old app keeps its data until you uninstall it.
- The launcher label is now "ForgeGen", to tell it apart from the old "ForgeGen (Beta)".

## build-1032
- App updates now come from the latest GitHub release (Settings → App Updates → Check for Updates); the Forge server is no longer involved.
- Every build is signed with the same key, so a new release installs over the previous one without losing data.
- Favourite images show their star right after the app starts, not only after something is toggled.
- Turning "background service" on or off in Settings now really starts or stops the persistent notification.
- Notification mode "Disabled" really hides progress; "Simple" is no longer shown as a different mode.
- "Wipe Application Data" can no longer wipe anything with no box ticked, and "App Settings" now resets the settings (server, presets and profiles are kept) instead of only the prompt.
- A timeout outside 1–600 s is corrected instead of breaking every connection (a negative value used to crash the app).
- Renaming a preset to an empty or already used name keeps the old name; typing a preset name no longer loses focus after every letter.
- The Seed field can be cleared and a new seed typed from scratch (it used to jump back to -1).
- Tag weight buttons treat "(tag)" as weight 1.1 instead of nesting brackets; setting the slider to 1.0 removes the weight.
- The queue shows LoRAs with negative weights, and an expanded job card stays expanded when jobs are moved.
- Gallery path breadcrumbs work for servers running on Linux.
- The system Back button closes the Settings overlay.
- The high-VRAM warning appears once when the image size crosses the limit, not on every change.
- The LoRA tags popup no longer shows the previous LoRA's tags while loading.
- No more double "preset loaded" / "defaults updated" messages or two update-download dialogs at once.
- Removed the "Show Foreground Service Notification" switch, which did nothing.
- The app shares only its update folder with the installer instead of the whole storage.
- Removed about 1600 lines of unused code.
- Fixed generations longer than the "Connection Timeout" setting (10 s by default) failing with a timeout and pausing the queue.
- Fixed the checkpoint picked in the UI being ignored: jobs kept forcing the model that was active at app start.
- The progress bar, ETA and live preview now update during generation (in the app and in the notification).
- Notification settings (batch/queue finished, Civitai sync) and the last update check date are no longer reset on every app start.
- Presets saved without prompts no longer overwrite the current prompts when loaded.
- Wildcards (__name__) work right after app start instead of only after opening the Wildcards screen.
- Generation data with Polish or other non-Latin characters is read correctly (no garbage at the start of recovered prompts).
- A regular HTTP 500 error is no longer reported as "server out of memory"; any paused queue now shows the reason and a Resume button.
- A queue left empty after an error is no longer silently paused.
- App lock (device PIN/biometrics) is now enforced on cold start, not only after returning from the background.
- Generation info is available again for images generated in the current session.
- "Recover last prompt" falls back to the last image generated on this device when the gallery is unavailable.
- Cancel buttons for prompt recovery and Civitai sync now actually stop the task.
- Gallery indexing no longer leaks network connections and retries images that failed to download.
- Adding/removing LoRAs keeps the prompt tidy (no ",," or double spaces) and negative LoRA weights are recognised.
- The generating job can no longer be moved in the queue.
- Removed duplicate model/sampler requests and the "Custom API missing" message shown on every start.
- Android 15: the background service stops cleanly when the system time limit for data sync services is reached.

## Earlier
- Completely migrated app settings, state, and queue persistence from Jetpack DataStore to Room Database for more robust local storage.
- Refactored settings architecture into a dedicated manager.
- Fixed a bug where UI section expanded/collapsed states (Prompts, Settings, LoRAs) were forcefully reverting to their defaults upon app restart.
- Replaced the old settings title bar with new collapsible inline sections for Prompts, Settings, and LoRAs.
- Made the Prompts section collapsible like other sections.
- UI elements (Prompts, Settings, LoRAs) now reliably save their expanded/collapsed state to Room DB automatically.
- Removed redundant Settings title and back arrow from the Settings overlay.
- Settings sections are now collapsed by default and their expanded/collapsed state is persisted across app launches.
- Overhauled the Gallery filtering system. It now includes advanced metadata tracking using a hyper-fast, memory-intersected local cache.
- Replaced the simple Model `FilterChip` UI with a collapsible checkbox list.
- Added comprehensive filtering capabilities for LoRAs (collapsible checkbox list).
- Introduced "AND" / "OR" matching toggles for both Models and LoRAs filters, allowing granular multi-tag queries.
- Added textual filter inputs for File Name and Prompt Tags (Positive and Negative).
- Filtering logic is now explicitly applied via a "Confirm" button rather than updating dynamically to prevent stuttering while typing.
- Added robust sorting options: Newest First, Oldest First, A-Z (Alphabetical), and Z-A (Reverse Alphabetical).
- Added Background and Cancel actions to the Gallery Sync process. These options appear 1 second after sync begins.
- Backgrounding the sync removes the blocking UI overlay and displays a silent progress notification in the Android status bar.
- Silenced logcat output for already-indexed images to reduce noise.
- Translated all source code comments from Polish to English.
