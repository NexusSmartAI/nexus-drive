# Security

## Report a problem
Please **do not open a public issue** for a security problem. Open the **Security** tab of this repository on GitHub and choose **Report a vulnerability**.
If that button is not there, open an issue that only asks for a private contact, without details.

Helpful: app version, Android version, steps, and what an attacker could do. Do not send your location or vehicle number.
This is a small project without fixed answer times.

## Supported versions
The project is in early development. Only the newest state of `main` gets repairs.

## What matters most here
- Anything other than a read request reaches the car, or something gets around `ObdGate`.
- A map file, a reply of a server or a reply of an adapter crashes the app or does more than it should.
- Another app gets data or does something through NexusDrive that it may not do by itself.
- A position, vehicle number or song name is stored or sent in a way that [docs/PRIVACY.md](docs/PRIVACY.md) does not describe.
- The direct camera preview keeps a camera after its card is hidden.

## Known limits
- The connection to an OBD adapter is not encrypted, because such adapters cannot do it.
- The Nexus Radar card does not check that the installed app is the real Radar. It hands over only an area to draw on.
- On a player with root or with changed system software, other programs can see everything.
