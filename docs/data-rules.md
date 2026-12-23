# Data rules

These rules apply to all the files in this repository. They also apply to the commit messages and to the releases.

**WARNING: DO NOT PUT PERSONAL DATA OR SECRETS IN THIS REPOSITORY. OTHER PERSONS CAN READ THEM. GIT KEEPS THEM IN ITS HISTORY AFTER YOU DELETE THEM.**

## Data that is not permitted

- The shares, quantities, prices or amounts of a user
- Names, addresses, telephone numbers and account numbers
- Passwords, tokens and signing keys
- Screenshots that show personal data

## Rules for a widget

1. Start each new widget with no user data.
2. Get the user data only from the user, on the phone.
3. Keep the user data only on the phone.
4. Keep `android:allowBackup` set to `false` in the app.
5. Send only the data that a service must have to give an answer.
6. Do not write user data in the system log.

## Rules for tests and examples

1. Use only new, fictitious data.
2. Use fictitious company names, for example "Acme".
3. Do not copy data from an installed app.

## If you find data that is not permitted

1. If the data is a password, a token or a key, cancel it immediately.
2. Remove the data from the files.
3. Remove the data from the Git history.
