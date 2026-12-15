# Mute catch sound

FishOnMC plays the vanilla challenge complete sound (`ui.toast.challenge_complete`) after every catch. It comes as a sound packet from the server, not from a toast: tacklebox blocks every toast (`mixin/ToastManagerMixin`) and the sound still played. FOECollab's `muteAdvancementSound` said the same ("plays on every fish catch"); after FOECollab support was dropped (2026-12-15) luna asked for tacklebox's own.

- Setting `muteCatchSound`, off by default. Settings > world > clutter, "mute catch sound", under hide xp popups.
- `display/CatchSound.mute` is true for exactly that sound id when the setting is on. `mixin/ClientPlayNetworkHandlerSoundMixin` cancels `onPlaySound` and `onPlaySoundFromEntity` at HEAD for it.
- Only server packets are checked. Sounds the mod plays itself (`SoundQueue`, triggers, whose default sound is challenge complete) go straight to the sound manager and still play.
- Plain `@Inject`, no `@Redirect`, so it is safe next to FOECollab's own mute.
- Tests: `display/CatchSoundTest` (off by default, only that id, other namespaces), `CatchSoundIntegrationTest` (saved setting to a real `PlaySoundS2CPacket`).

Not run in game yet: catches are quiet with it on, and triggers using challenge complete still ding.
