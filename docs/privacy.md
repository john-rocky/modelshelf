# Model Shelf privacy policy

Model Shelf runs AI models on your phone, and your prompts and the models' answers are processed there.
The app sends the developer nothing except the reports you choose to send about a model's answer.
Other services receive requests from the app, for example when it asks for the model lists, when you download a model, or when you use a feature that connects to them.

This policy covers Model Shelf for Android from version 1.0.23.1, package `io.github.johnrocky.modelshelf`.

## Who makes Model Shelf

Model Shelf is developed by [john-rocky](https://github.com/john-rocky) on GitHub, called "the developer" on this page.
Its source code is public at <https://github.com/john-rocky/modelshelf>.

## What the developer receives: reports about answers

The app sends a report only when you tap **Report** on a model's answer and then tap **Send**.
Before you send it, the app shows every field of the report.
A report contains:

- the reason you pick: Offensive or hateful, Sexual content, Dangerous or harmful, or Other;
- your comment, if you write one;
- the text of the answer;
- the name of the model and the name of its file;
- the version of Model Shelf;
- your prompt, only if you tick **Include my prompt**, which starts unticked.

The app adds no account, device identifier or location to a report.
Your comment, the answer and a prompt you include are sent as they are, so check them for personal details before you tap **Send**.
The app sends the report over HTTPS to a Google Form that belongs to the developer.

The developer uses reports only to look into the reported answers and the models that gave them.
The developer does not sell reports or give them to anyone else.

Google runs Google Forms, and [Google's privacy policy](https://policies.google.com/privacy) covers Google's part.

## What other services receive

Every service the app connects to sees your phone's IP address, as with any internet connection.

### Model lists and model downloads

When the app starts, it asks Hugging Face and GitHub (Google AI Edge Gallery's model list) for the model lists.
When you download a model from these lists, the app gets its files from Hugging Face, or from another address that Google AI Edge Gallery's list gives for that model.
For example, the cutout model for Scrapbook comes from Google's storage.googleapis.com.
These requests ask for a list or a file, and carry no account details unless you enter a Hugging Face access token in Settings.
The app sends that token only to Hugging Face, with model downloads and model-detail requests.

[Hugging Face's privacy policy](https://huggingface.co/privacy), [GitHub's privacy statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement) and [Google's privacy policy](https://policies.google.com/privacy) cover what these services receive.

### Agent Skills

In Agent Skills, a model can use small tools called skills, and you can turn each skill on or off.
Some built-in skills start turned on, including `query-wikipedia` and `interactive-map`.
A model uses a skill that is turned on whenever it decides to, without asking you first.
These built-in skills connect to other services:

- `query-wikipedia` and `learn-something-new` send the words the model looks up to Wikipedia;
- `interactive-map` sends the place name to Google Maps;
- `qr-code`, `learn-something-new` and `text-spinner` load code, fonts or a model for their pages from jsDelivr, cdnjs (served by Cloudflare), Google Fonts or Google's storage.googleapis.com.

A skill you add yourself runs its own code, which receives what the model sends to it and can pass it on to other services.
A secret you save for a skill is given to that skill's code.
An MCP server you add receives what the model sends to its tools, and only after you allow that tool, for one request or for all.
The app connects to each MCP server you added when you add it and each time you open Agent Skills, to list its tools.
These connections send the app's name and version, and any header you set for that server.

[The Wikimedia Foundation's privacy policy](https://foundation.wikimedia.org/wiki/Policy:Privacy_policy), [Google's privacy policy](https://policies.google.com/privacy), [Cloudflare's privacy policy](https://www.cloudflare.com/privacypolicy/) and jsDelivr's privacy policy cover what these services receive.

### Speech

For speech recognition, a speech engine on the phone turns your voice into text.
When no on-device engine is ready, or when you choose it, the app uses Android's speech recognition service instead, which handles your voice under its own provider's terms.
Google's ML Kit and AICore, which some speech engines use, may download speech models under Google's terms.
For text-to-speech, the app uses its own speech engine, Google's ML Kit or Android's text-to-speech engine, and from Android's engine it lists only voices that work without a network.

### Links, sharing and drafts

When the app opens a web page, for example when you tap a link, the website receives the request, including any words in its address.
When you share something, or a skill prepares an email, a text message or a calendar event, the app hands it to another app on your phone, such as your email, messaging or calendar app, and that app handles it under its own terms.

### Other apps on your phone

The local API lets other apps on your phone use your downloaded models, but only with a token from Model Shelf.
An app gets a token when it asks and you tap Allow on Model Shelf's Connect screen.
An app you allow can send text and audio to the models and read the answers, and what it does with the answers is up to that app.
The local API listens only inside the phone, so a computer can reach it only through a connection to the phone that you set up yourself.
Settings > Local API can also copy a token for a computer you control, and whatever sends that token can use the local API too.
You can remove an app's access in Settings > Local API.

### Android backup

The app does not exclude any of its data from Android backup.
If backup is on for your phone, Android can copy the app's data, such as your chats, your settings and the secrets and tokens you stored, to your Google Drive.

### Usage logs

Some Google libraries inside the app try to send usage logs to Google, and the app cuts these connections before any log is sent.
Google's servers still see each attempt and your phone's IP address.

## What stays on your phone

Apart from what the sections above name, your data stays on your phone, including your chats, the photos, recordings and files you give a model, and the calendar events a skill reads.
The app uses the camera, the microphone and your calendar for the features that need them, and only after you allow each one in Android's permission prompt.
The app cannot see your photo library; you choose which photos or videos to give it with Android's photo picker.

Model Shelf has no accounts of its own, no ads, no in-app purchases and no analytics.
It does not use the advertising ID and does not ask for your location.

## Security

The app uses HTTPS for the model lists, for downloads from those lists, and for reports.

## Keeping and deleting your data

You can delete chats, downloaded models, the skills you added and MCP servers in the app, and turn off built-in skills.
A secret you saved for a skill, or a header you set for an MCP server, stays on the phone after you delete that skill or server.
Uninstalling the app removes its data from the phone, but not the pictures and video clips you saved, things you shared with other apps, or Android backups.
If you install the app again, Android may restore its data from your backup.

The developer keeps reports for up to 90 days and then deletes them.
To have a report deleted sooner, email the developer at the address on Model Shelf's Google Play page.
Because reports carry no account or device identifier, write the model name, the reason, and a few words of your comment or of the answer, so the developer can find your report and delete it.

## Contact

For questions about privacy, email the developer at the address on Model Shelf's Google Play page.

## Changes to this policy

When a new version of the app changes what data leaves the phone, this page changes with it.
