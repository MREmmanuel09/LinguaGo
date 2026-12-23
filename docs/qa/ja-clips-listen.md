# Escucha de clips japoneses (ES→JA)

Documento generado por `tools/tts/qa_ja_clips.py` a partir de
`content/content-es-ja/src/main/assets/pronunciations/manifest.json` y sus
clips Opus. Es una foto del estado actual: re-ejecuta el script tras
regenerar clips.

```bash
python3 tools/tts/qa_ja_clips.py
```

## Resumen técnico

| Métrica | Valor |
|---|---|
| Clips en el manifiesto | 769 |
| Tamaño total de los clips | 1.548.645 bytes (1.48 MiB) |
| Duración media / mínima / máxima | 0.634 s / 0.130 s / 1.826 s |
| Bitrate medio | 25.4 kbps |
| Hashes SHA-256 correctos | 769 |
| Hashes SHA-256 fallidos | 0 |
| Clips silenciosos (RMS < -60 dBFS) | 0 |
| Duración anómala: corta (< 0.15 s) | 4 |
| Duración anómala: larga (> 2 s) | 0 |
| Clips sin lectura inferida | 2 |
| Opus huérfanos (sin entrada en el manifiesto) | 0 |
| Duración | granule de las páginas Ogg (stdlib) |
| RMS | `ffmpeg volumedetect` |

## Clips marcados por la herramienta

### Duración corta (< 0.15 s) (4)

- `ja/いえ` (0.147 s)
- `ja/おそい` (0.130 s)
- `ja/居間` (0.144 s)
- `ja/犬` (0.145 s)

## Tabla de escucha

Marca una opción por fila (`ok`, `raro` o `silencio`). La columna
«Auto» resume lo que ya detectó el script: `hash`, `silencio`,
`corto`, `largo` o `falta`; `—` significa sin avisos.

«Lectura» sale de `es-ja-readings.json`; `†` indica que la superficie
no aparece tal cual y la lectura se compuso segmentando el corpus
(el romaji es una transliteración aproximada).

| Clave | Archivo | Duración (s) | Lectura | Romaji | Auto | Escucha |
|---|---|---|---|---|---|---|
| `ja/あいさつ` | `ja-4cc59ba779.opus` | 0.682 | あいさつ | aisatsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あさこはん` | `ja-16c4074ea8.opus` | 0.762 | あさごはん | asagohan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あさこはんはなんしてすか` | `ja-3a0d74acad.opus` | 1.826 | あさごはん は なん じ です か† | asagohan wa nan ji desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あした` | `ja-49025ee3ce.opus` | 0.561 | あした | ashita | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あたま` | `ja-c88c30ff00.opus` | 0.474 | あたま | atama | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あたまかいたいてす` | `ja-b08c440092.opus` | 1.268 | あたま が いたい です† | atama ga itai desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あに` | `ja-c79bfbd379.opus` | 0.289 | あ に† | a ni | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/あね` | `ja-fab92c1e64.opus` | 0.337 | あ ね† | a ne | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ありかとう` | `ja-5d2aa78f1b.opus` | 0.719 | ありがとう | arigatou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いい` | `ja-00e6f56a86.opus` | 0.181 | いい | ii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いいとおもいます` | `ja-ee25bad913.opus` | 1.013 | いい と おもい ます† | ii to omoi masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いえ` | `ja-eef49461c5.opus` | 0.147 | いえ | ie | corto | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いきたい` | `ja-b695e8358a.opus` | 0.758 | いき たい† | iki tai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いきました` | `ja-68ef4e4e78.opus` | 0.769 | いき まし た† | iki mashi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いきます` | `ja-3c43775331.opus` | 1.080 | いき ます† | iki masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いきませんてした` | `ja-63d9197bbb.opus` | 1.134 | いき ませ んで し た† | iki mase nde shi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いたい` | `ja-63c00c6522.opus` | 0.436 | いたい | itai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いち` | `ja-f997b631d0.opus` | 0.515 | いち | ichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いっしょに` | `ja-c79137458d.opus` | 0.624 | いっしょ に† | issho ni | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いつてすか` | `ja-c57a0df805.opus` | 0.817 | いつ です か† | itsu desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/いもうと` | `ja-6469a7ca69.opus` | 0.663 | いもうと | imouto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/えいか` | `ja-07c51ec0a2.opus` | 0.422 | えいが | eiga | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/えいかかすきてす` | `ja-a6d4747024.opus` | 1.135 | えいが が すき です† | eiga ga suki desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/えき` | `ja-aa6418b236.opus` | 0.392 | えき | eki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/えきはとこてすか` | `ja-c5135bbdcd.opus` | 1.225 | えき は どこ です か† | eki wa doko desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おいしい` | `ja-4c4eca8db5.opus` | 0.514 | おいしい | oishii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おいしかったてす` | `ja-484347aa6b.opus` | 1.031 | おいしかっ た です† | oishika ta desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おおきい` | `ja-c3534a83e4.opus` | 0.481 | おおきい | ookii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おしき` | `ja-6b9b54f7ef.opus` | 0.654 | おじぎ | ojigi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おすすめ` | `ja-857727123e.opus` | 0.630 | おすすめ | osusume | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おそい` | `ja-b8e1823cf8.opus` | 0.130 | おそい | osoi | corto | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おちゃ` | `ja-4e2607b269.opus` | 0.172 | お ちゃ† | o cha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おとうと` | `ja-a679cebb31.opus` | 0.648 | おとうと | otouto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おなか` | `ja-d95a7d7e10.opus` | 0.521 | おなか | onaka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おはようこさいます` | `ja-1674337938.opus` | 1.332 | おはよう ござい ます† | ohayou gozai masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おもう` | `ja-fc245e1118.opus` | 0.345 | お もう† | o mou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おゆ` | `ja-69779d8e85.opus` | 0.286 | お ゆ† | o yu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おんかく` | `ja-86a8d7801d.opus` | 0.577 | おんがく | ongaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/おんかくかすきてす` | `ja-71778a6478.opus` | 1.200 | おんがく が すき です† | ongaku ga suki desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かいき` | `ja-e547496d7c.opus` | 0.877 | かいぎ | kaigi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かいしゃ` | `ja-d9bce1e02d.opus` | 0.624 | か いしゃ† | ka isha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かいしゃてはたらいています` | `ja-d6184f9563.opus` | 1.585 | か いしゃ で はたらい て い ます† | ka isha de hatarai te i masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かき` | `ja-8008e69dfa.opus` | 0.435 | かぎ | kagi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かきをくたさい` | `ja-4863dfc5f6.opus` | 1.002 | かぎ を ください† | kagi o kudasai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かくせい` | `ja-19a6f8174b.opus` | 0.607 | がく せい† | gaku sei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かくせいてす` | `ja-f4781bb493.opus` | 0.819 | がく せい です† | gaku sei desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かせ` | `ja-590c04eda0.opus` | 0.417 | かぜ | kaze | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かせてす` | `ja-8537d1e296.opus` | 0.628 | かぜ です† | kaze desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かそく` | `ja-66fba3a50c.opus` | 0.566 | かぞく | kazoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かっこう` | `ja-45987e0e29.opus` | 0.505 | がっこう | gakkou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かっこうはここてす` | `ja-0b59ee62a0.opus` | 1.226 | がっこう は ここ です† | gakkou wa koko desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/かようひ` | `ja-bd72e33e4f.opus` | 0.598 | かよう び† | kayou bi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/から` | `ja-8e6c7a09b8.opus` | 0.448 | から | kara | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/きのう` | `ja-8baad33b11.opus` | 0.479 | きのう | kinou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/きょう` | `ja-3b4ac08cf2.opus` | 0.207 | きょう | kyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/きょうはけつようひてす` | `ja-87d2512f61.opus` | 1.722 | きょう は げつ ようび です† | kyou wa getsu youbi desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/きらい` | `ja-1d44eb6d74.opus` | 0.480 | きらい | kirai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/きんようひ` | `ja-4ab363427b.opus` | 0.675 | きん ようび† | kin youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/くすり` | `ja-87038a8cb2.opus` | 0.363 | くすり | kusuri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/くすりをくたさい` | `ja-6cbc22ccfb.opus` | 1.069 | くすり を ください† | kusuri o kudasai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/くたさい` | `ja-66b4ee9e62.opus` | 0.599 | ください | kudasai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/けか` | `ja-deb2e79499.opus` | 0.388 | けが | kega | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/けつようひ` | `ja-35f20f5b8d.opus` | 0.704 | げつ ようび† | getsu youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/けりをつける` | `ja-a823632b6a.opus` | 0.845 | けり を つける† | keri o tsukeru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ここ` | `ja-e87b90987e.opus` | 0.380 | ここ | koko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/こはん` | `ja-39d1bafa30.opus` | 0.470 | ごはん | gohan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/こはんをたへます` | `ja-429e9be896.opus` | 1.181 | ごはん を たべ ます† | gohan o tabe masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/こみ` | `ja-b24afebdb5.opus` | 0.243 | ごみ | gomi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/こんにちは` | `ja-3120fc9393.opus` | 0.593 | こんにちは | konnichiha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/こんはんは` | `ja-23bed196e9.opus` | 0.698 | こんばんは | konbanha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/さかな` | `ja-c72b72565b.opus` | 0.564 | さかな | sakana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/さようなら` | `ja-3530e05e88.opus` | 0.812 | さようなら | sayounara | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/さん` | `ja-a091be2be8.opus` | 0.220 | さん | san | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/しかん` | `ja-b06b5e2fb7.opus` | 0.485 | じかん | jikan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/しこと` | `ja-be59f7cb37.opus` | 0.600 | しごと | shigoto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/しゅう` | `ja-68cc215007.opus` | 0.290 | じゅう | juu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/すいようひ` | `ja-17460eb6f8.opus` | 0.746 | すい ようび† | sui youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/すき` | `ja-ec59c073c2.opus` | 0.254 | すき | suki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/すみません` | `ja-35fbdc563e.opus` | 0.813 | すみ ませ ん† | sumi mase n | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/する` | `ja-7a5ed55a33.opus` | 0.347 | する | suru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/せき` | `ja-fd3d10469f.opus` | 0.383 | せき | seki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/せんしゅう` | `ja-18c9fe5134.opus` | 0.675 | せんしゅう | senshuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/せんせい` | `ja-194569c8a1.opus` | 0.606 | せんせい | sensei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/そこ` | `ja-54c41885eb.opus` | 0.402 | そこ | soko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たいかく` | `ja-5db4f1f3b6.opus` | 0.652 | だいがく | daigaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たいかくてへんきょうしています` | `ja-787c80c50c.opus` | 1.744 | だいがく で べんきょう し て い ます† | daigaku de benkyou shi te i masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たかい` | `ja-eb8aef9fd8.opus` | 0.526 | たかい | takai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たから` | `ja-84019cdb6f.opus` | 0.495 | だ から† | da kara | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たたし` | `ja-1975e25a18.opus` | 0.561 | ただし | tadashi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たのしい` | `ja-9f2f1968be.opus` | 0.599 | たのしい | tanoshii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たのしいとおもいます` | `ja-0b307a0935.opus` | 1.331 | たのしい と おもい ます† | tanoshii to omoi masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たのしかった` | `ja-2254c1d8be.opus` | 0.847 | たのしかっ た† | tanoshika ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たのしかったてす` | `ja-19cf1e9d5e.opus` | 1.093 | たのしかっ た です† | tanoshika ta desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たへました` | `ja-df4d5930dc.opus` | 0.770 | たべ まし た† | tabe mashi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たへます` | `ja-c427a1681e.opus` | 0.721 | たべ ます† | tabe masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たへませんてした` | `ja-61977dea82.opus` | 1.140 | たべ ませ んで し た† | tabe mase nde shi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たれ` | `ja-23590410a0.opus` | 0.474 | だれ | dare | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/たれてすか` | `ja-bc3d469324.opus` | 0.813 | だれ です か† | dare desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ちいさい` | `ja-5b1c01633d.opus` | 0.830 | ちいさい | chiisai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ちち` | `ja-cac2c80d83.opus` | 0.200 | ちち | chichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/つもり` | `ja-a4d8457532.opus` | 0.534 | つもり | tsumori | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/てす` | `ja-540beb9e18.opus` | 0.331 | です | desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ても` | `ja-7b2010234d.opus` | 0.413 | で も† | de mo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/てんしゃ` | `ja-96a9dae267.opus` | 0.513 | でんしゃ | densha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とこ` | `ja-816604f999.opus` | 0.460 | どこ | doko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とこにいきましたか` | `ja-603aba6aee.opus` | 1.275 | どこ に いき まし た か† | doko ni iki mashi ta ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とちら` | `ja-eb0dc7c04f.opus` | 0.587 | どちら | dochira | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とちらかはやいてすか` | `ja-2532a8ab59.opus` | 1.514 | どちら が はやい です か† | dochira ga hayai desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とても` | `ja-0ed42c0a16.opus` | 0.514 | とても | totemo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ともたち` | `ja-09573ff8ea.opus` | 0.663 | ともだち | tomodachi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/とようひ` | `ja-2044d0d15d.opus` | 0.614 | ど ようび† | do youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なな` | `ja-6a3feb2037.opus` | 0.412 | なな | nana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なに` | `ja-ad2adbd482.opus` | 0.304 | なに | nani | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なにをしましたか` | `ja-5776108585.opus` | 1.237 | なに を し まし た か† | nani o shi mashi ta ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なにをするつもりてすか` | `ja-8306005283.opus` | 1.637 | なに を する つもり です か† | nani o suru tsumori desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なまえ` | `ja-e5da59f9ec.opus` | 0.584 | なまえ | namae | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なんさい` | `ja-2347d90f0a.opus` | 0.609 | なん さい† | nan sai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なんさいてすか` | `ja-b0bb2e238b.opus` | 1.070 | なん さい です か† | nan sai desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なんようひ` | `ja-1a1c6ebafe.opus` | 0.731 | なん ようび† | nan youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/なんようひてすか` | `ja-7347ead698.opus` | 1.142 | なん ようび です か† | nan youbi desu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/にく` | `ja-0ba7673fba.opus` | 0.391 | にく | niku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/にちようひ` | `ja-4c417ee429.opus` | 0.864 | にち ようび† | nichi youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/にんしん` | `ja-2e05224763.opus` | 0.504 | にんじん | ninjin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ねたん` | `ja-6605daa52e.opus` | 0.494 | ねだん | nedan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ねつ` | `ja-574f3cf180.opus` | 0.415 | ねつ | netsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ねつかあります` | `ja-b9ec424ac8.opus` | 0.995 | ねつ が あり ます† | netsu ga ari masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/のと` | `ja-4b0f6267bd.opus` | 0.562 | のど | nodo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/のほうか` | `ja-1019eac9c6.opus` | 0.611 | の ほう が† | no hou ga | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/のみます` | `ja-2024bda8b2.opus` | 0.690 | のみ ます† | nomi masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/はしめまして` | `ja-7750e79514.opus` | 0.935 | はじめ まし て† | hajime mashi te | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/はたらく` | `ja-813b976017.opus` | 0.723 | はたらく | hataraku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/はち` | `ja-17d9ce6fca.opus` | 0.210 | はち | hachi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/はは` | `ja-8174c8f86e.opus` | 0.188 | はは | haha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/はやい` | `ja-b9272518ab.opus` | 0.486 | はやい | hayai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ひと` | `ja-7aa049aee5.opus` | 0.359 | ひと | hito | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ひょういん` | `ja-a1ad72c60b.opus` | 0.586 | びょういん | byouin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ひらかな` | `ja-8fdaced2e7.opus` | 0.634 | ひらがな | hiragana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/へや` | `ja-65a408a475.opus` | 0.222 | へや | heya | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/へやはありますか` | `ja-c3466334ff.opus` | 1.192 | へや は あり ます か† | heya wa ari masu ka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/へやをよやくしたいてす` | `ja-6108afe887.opus` | 1.568 | へや を よ やくし たい です† | heya o yo yakushi tai desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/へんきょう` | `ja-88d12dd599.opus` | 0.621 | べんきょう | benkyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/へんきょうするつもりてす` | `ja-dae6cdd122.opus` | 1.442 | べんきょう する つもり です† | benkyou suru tsumori desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ほったくり` | `ja-98b72a7e1b.opus` | 0.723 | ぼったくり | bottakuri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ました` | `ja-efad1ca755.opus` | 0.570 | まし た† | mashi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ます` | `ja-128da80b93.opus` | 0.485 | まず | mazu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ませんてした` | `ja-8f31f1df7f.opus` | 0.936 | ませ んで し た† | mase nde shi ta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/まっすく` | `ja-a08ae34074.opus` | 0.542 | まっすぐ | massugu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/まて` | `ja-00e6b5c350.opus` | 0.453 | まで | made | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/みす` | `ja-8cbdb90a07.opus` | 0.272 | みず | mizu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/みすをのみます` | `ja-945d4f9f94.opus` | 1.024 | みず を のみ ます† | mizu o nomi masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/みせ` | `ja-ac2cc65764.opus` | 0.433 | みせ | mise | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/みます` | `ja-a1ad38211c.opus` | 0.613 | み ます† | mi masu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/もくようひ` | `ja-c4e8d9b8a3.opus` | 0.782 | もく ようび† | moku youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/やすい` | `ja-84fd9d9358.opus` | 0.542 | やすい | yasui | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/やま` | `ja-c158bd90c4.opus` | 0.260 | やま | yama | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/よてい` | `ja-b9b5b90baa.opus` | 0.522 | よてい | yotei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/よやく` | `ja-05539ce347.opus` | 0.524 | よ やく† | yo yaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/より` | `ja-c9f292f3c9.opus` | 0.396 | より | yori | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/よん` | `ja-879074bd54.opus` | 0.290 | よん | yon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/らいけつ` | `ja-e9054adab9.opus` | 0.648 | らい げつ† | rai getsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/らいしゅう` | `ja-36bbbe35a1.opus` | 0.881 | らいしゅう | raishuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/りょこう` | `ja-70d560798d.opus` | 0.569 | りょこう | ryokou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/りょこうするつもりてす` | `ja-51475906a1.opus` | 1.442 | りょこう する つもり です† | ryokou suru tsumori desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/りんこ` | `ja-944cd90d3f.opus` | 0.505 | りんご | ringo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ろく` | `ja-6ba0c9add1.opus` | 0.517 | ろく | roku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/わたし` | `ja-66ff18a666.opus` | 0.623 | わたし | watashi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/わたしのかそく` | `ja-c01645b0f7.opus` | 1.111 | わたし の かぞく† | watashi no kazoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/わたしのちち` | `ja-89c3c0c82e.opus` | 0.935 | わたし の ちち† | watashi no chichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/わたしのはは` | `ja-b492f5fb49.opus` | 0.911 | わたし の はは† | watashi no haha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/わたしはこさいてす` | `ja-495b7f4ef0.opus` | 1.334 | わたし は ご さい です† | watashi wa go sai desu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アイスクリーム` | `ja-dcff1a1b18.opus` | 0.782 | あいす くりーむ† | aisu kuriimu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アカウント` | `ja-7bae050b35.opus` | 0.736 | あかうんと | akaunto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アトハイス` | `ja-99cfac8f63.opus` | 0.805 | あどばいす | adobaisu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アハート` | `ja-dcbf2c9f55.opus` | 0.779 | あぱーと | apaato | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アフリ` | `ja-9404c59403.opus` | 0.484 | あぷり | apuri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/アレハ` | `ja-44e77508c9.opus` | 0.481 | あれぱ | arepa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ウェフサイト` | `ja-e8a2b501a7.opus` | 0.917 | うぇぶさいと | webusaito | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/エレヘーター` | `ja-b6a2ab7b88.opus` | 0.968 | えれべーたー | erebeetaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/オフィス` | `ja-56f4a19103.opus` | 0.571 | おふぃす | ofisu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/オレンシ` | `ja-0c9559ba35.opus` | 0.612 | おれんじ | orenji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/カタカナ` | `ja-7b9aea66d7.opus` | 0.638 | かたかな | katakana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/カート` | `ja-a1d86a9e6e.opus` | 0.640 | かーど | kaado | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/キャラリー` | `ja-4b07279fb8.opus` | 0.577 | ぎゃらりー | gyararii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/キャンセル` | `ja-c1ec12e958.opus` | 0.626 | きゃんせる | kyanseru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/キーホート` | `ja-d3daf9bf8b.opus` | 0.919 | きーぼーど | kiiboodo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/クラウト` | `ja-719fa21fe8.opus` | 0.596 | くらうど | kuraudo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/クレーソーン` | `ja-cee8bee4c7.opus` | 0.602 | ぐれー ぞーん† | guree zoon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/クレーム` | `ja-c3d565ecc6.opus` | 0.559 | くれーむ | kureemu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ケーキ` | `ja-bedace66c7.opus` | 0.772 | けーき | keeki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ケート` | `ja-30ce844f7b.opus` | 0.567 | げーと | geeto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ケーム` | `ja-de8a244257.opus` | 0.536 | げーむ | geemu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コメティ` | `ja-8a399657d5.opus` | 0.610 | こめでぃ | komedi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コメント` | `ja-c9dc39ee62.opus` | 0.605 | こめんと | komento | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コンサート` | `ja-2f44edf778.opus` | 0.813 | こんさーと | konsaato | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コンヒューター` | `ja-6bfe11aac3.opus` | 1.067 | こんぴゅーたー | konpyuutaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コート` | `ja-06e2a92ac9.opus` | 0.539 | こーと | kooto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/コーヒー` | `ja-bbb4132233.opus` | 0.767 | こーひー | koohii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/サッカー` | `ja-59b17aeed0.opus` | 0.793 | さっかー | sakkaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/サンフル` | `ja-49c021cb52.opus` | 0.631 | さんぷる | sanpuru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/サーヒス` | `ja-99a6a3130c.opus` | 0.859 | さーびす | saabisu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/シム` | `ja-fe8049438b.opus` | 0.304 | じむ | jimu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/シャツ` | `ja-b199b3d42d.opus` | 0.544 | しゃつ | shatsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/シュース` | `ja-3e79ec1540.opus` | 0.663 | じゅーす | juusu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ショッヒンクセンター` | `ja-bb98c8150a.opus` | 1.227 | しょっぴんぐ せんたー† | shoppingu sentaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/シリアル` | `ja-b99bfa58c8.opus` | 0.653 | しりある | shiriaru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/シースン` | `ja-94c0dbbbf5.opus` | 0.682 | しーずん | shiizun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ストーリー` | `ja-4594d69abc.opus` | 0.725 | すとーりー | sutoorii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/スホン` | `ja-9dfb6ce992.opus` | 0.581 | ずぼん | zubon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/スホーツ` | `ja-1d7d740dbe.opus` | 0.905 | すぽーつ | supootsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/スーツケース` | `ja-c3f65f8943.opus` | 1.071 | すーつけーす | suutsukeesu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/スーハー` | `ja-fc3325213f.opus` | 0.774 | すーぱー | suupaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/スーフ` | `ja-ed0f3758a4.opus` | 0.519 | すーぷ | suupu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ソファ` | `ja-5d22c1d81b.opus` | 0.517 | そふぁ | sofa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/タコス` | `ja-c84c7e12e6.opus` | 0.607 | たこす | takosu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/タフレット` | `ja-893e0ed278.opus` | 0.739 | たぶれっと | taburetto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/タンコ` | `ja-e9c81efb00.opus` | 0.469 | たんご | tango | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ターミナル` | `ja-b21328b748.opus` | 0.719 | たーみなる | taaminaru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/チェックアウト` | `ja-53c86fc202.opus` | 0.849 | ちぇっくあうと | chiekkuauto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/チェックイン` | `ja-9f7435a82a.opus` | 0.695 | ちぇっく いん† | chiekku in | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/チケット` | `ja-ac49e5a750.opus` | 0.626 | ちけっと | chiketto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/チョコレート` | `ja-164e7a0472.opus` | 0.801 | ちょこれーと | chokoreeto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/チース` | `ja-daa4fa3f47.opus` | 0.814 | ちーず | chiizu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/テニス` | `ja-b2e8f02ecf.opus` | 0.577 | てにす | tenisu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/テータ` | `ja-31345e2fd0.opus` | 0.547 | でーた | deeta | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/テーフル` | `ja-0d39d60c34.opus` | 0.633 | てーぶる | teeburu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/トイレ` | `ja-e473df473a.opus` | 0.482 | といれ | toire | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/トキュメンタリー` | `ja-1a30988f8c.opus` | 1.048 | どきゅめんたりー | dokyumentarii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/トマト` | `ja-a58ab2381d.opus` | 0.539 | とまと | tomato | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/トラマ` | `ja-3eaa64ed97.opus` | 0.504 | どらま | dorama | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/トレス` | `ja-11a532384b.opus` | 0.515 | どれす | doresu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ニュース` | `ja-3f95e2fe42.opus` | 0.543 | にゅーす | nyuusu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ネットワーク` | `ja-56a7ee6fd5.opus` | 0.875 | ねっとわーく | nettowaaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ノート` | `ja-46a5cabc38.opus` | 0.647 | のーと | nooto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハエリア` | `ja-56395eb583.opus` | 0.569 | ぱえりあ | paeria | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハス` | `ja-351c6ec838.opus` | 0.418 | ばす | basu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハスケットホール` | `ja-cc45eb41d4.opus` | 1.135 | ばすけっとぼーる | basukettobooru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハスホート` | `ja-e343f69b10.opus` | 0.915 | ぱすぽーと | pasupooto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハスワート` | `ja-b881244644.opus` | 0.946 | ぱすわーど | pasuwaado | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハトミントン` | `ja-0bb48452d6.opus` | 0.849 | ばどみんとん | badominton | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハナナ` | `ja-044720ee1c.opus` | 0.520 | ばなな | banana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハレーホール` | `ja-e53713442f.opus` | 0.903 | ばれーぼーる | bareebooru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハン` | `ja-9f1ffd1fbd.opus` | 0.275 | ぱん | pan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ハーセント` | `ja-884f55722f.opus` | 0.852 | ぱーせんと | paasento | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ヒサ` | `ja-fe3502092a.opus` | 0.457 | ぴざ | piza | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ヒックフラサー` | `ja-decc8a9505.opus` | 0.883 | びっぐ ぶらざー† | biggu burazaa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ヒーチ` | `ja-6b4f9ed21c.opus` | 0.714 | びーち | biichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フェイクニュース` | `ja-83cca1b604.opus` | 0.894 | ふぇいく にゅーす† | feiku nyuusu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フォルタ` | `ja-f27ec43e1b.opus` | 0.572 | ふぉるだ | foruda | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フライハシー` | `ja-688dba5dc3.opus` | 0.879 | ぷらいばしー | puraibashii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フラメンコ` | `ja-67c3e89762.opus` | 0.752 | ふらめんこ | furamenko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フロシェクト` | `ja-9563ab70f6.opus` | 0.780 | ぷろじぇくと | purojiekuto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フロセス` | `ja-53860620d3.opus` | 0.690 | ぷろせす | purosesu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/フール` | `ja-9790ab8c25.opus` | 0.528 | ぷーる | puuru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ヘット` | `ja-b6febd0617.opus` | 0.589 | べっど | beddo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ヘン` | `ja-71c47b5b74.opus` | 0.282 | ぺん | pen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ホッフ` | `ja-0285f30b83.opus` | 0.456 | ぽっぷ | poppu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ホテル` | `ja-7ad0578bb8.opus` | 0.513 | ほてる | hoteru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ホトルネック` | `ja-5a09861484.opus` | 0.865 | ぼとる ねっく† | botoru nekku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/メッセーシ` | `ja-5fca22b725.opus` | 0.846 | めっせーじ | messeeji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/メニュー` | `ja-3f6f9b1634.opus` | 0.599 | めにゅー | menyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/メール` | `ja-d86f5b831f.opus` | 0.470 | めーる | meeru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ライオン` | `ja-bf887758c7.opus` | 0.690 | らいおん | raion | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ラクヒー` | `ja-abb5d8acd2.opus` | 0.692 | らぐびー | ragubii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/リサイクル` | `ja-ac590d67ff.opus` | 0.768 | りさいくる | risaikuru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/リスク` | `ja-a1b6f04a25.opus` | 0.615 | りすく | risuku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/リュック` | `ja-a5e2558a0e.opus` | 0.483 | りゅっく | ryukku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/レストラン` | `ja-58c253fc43.opus` | 0.711 | れすとらん | resutoran | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/ロック` | `ja-04fecf0808.opus` | 0.470 | ろっく | rokku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/一冊` | `ja-dd04aa9cc9.opus` | 0.957 | いち さつ† | ichi satsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/一時` | `ja-bcb9e1df4a.opus` | 0.632 | いちじ | ichiji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/一貫性` | `ja-527b4d1d9d.opus` | 0.792 | いっかんせい | ikkansei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/一週間` | `ja-deb3d91d55.opus` | 1.480 | いち しゅうかん† | ichi shuukan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/一部` | `ja-5293ae879c.opus` | 0.611 | いちぶ | ichibu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/三冊` | `ja-e991f76a2a.opus` | 0.699 | さん さつ† | san satsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/三十` | `ja-d275311ca9.opus` | 0.628 | さんじゅう | sanjuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/三時` | `ja-c68e3dbbf5.opus` | 0.585 | さん じ† | san ji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/中心` | `ja-fab48bbcb9.opus` | 0.674 | ちゅうしん | chuushin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/主張` | `ja-5872628103.opus` | 0.557 | しゅちょう | shuchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/予備費` | `ja-9f6c150f83.opus` | 0.447 | よびひ | yobihi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/予測` | `ja-46a2ff9bc3.opus` | 0.625 | よそく | yosoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/予算` | `ja-5411b41bba.opus` | 0.522 | よさん | yosan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/予約` | `ja-a6b817c76a.opus` | 0.551 | よやく | yoyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/予防原則` | `ja-f457b99214.opus` | 1.010 | よぼう げんそく† | yobou gensoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/事実` | `ja-54cacc8b7f.opus` | 0.619 | じじつ | jijitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/事情` | `ja-b50a14a0d4.opus` | 0.716 | じじょう | jijou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/二冊` | `ja-8cd47622e2.opus` | 0.592 | に さつ† | ni satsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/二十` | `ja-f5a2df0d0f.opus` | 0.622 | にじゅう | nijuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/二千円` | `ja-97661eb71d.opus` | 0.667 | にせん えん† | nisen en | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/二時` | `ja-d4426405a3.opus` | 0.188 | に じ† | ni ji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/二極化` | `ja-177595e369.opus` | 0.880 | にきょくか | nikyokuka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/五千円` | `ja-07928d1f9c.opus` | 0.623 | ごせん えん† | gosen en | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/五百円` | `ja-14707a6e11.opus` | 0.673 | ごひゃく えん† | gohyaku en | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/交渉` | `ja-c7709c22ac.opus` | 0.567 | こうしょう | koushou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/人員` | `ja-611ac96cb3.opus` | 0.588 | じんいん | jin'in | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/人員削減` | `ja-441362ada1.opus` | 1.013 | じんいん さくげん† | jin'in sakugen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/人気` | `ja-c6dbbcc2f3.opus` | 0.524 | にんき | ninki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/人生` | `ja-ce660823c6.opus` | 0.533 | じんせい | jinsei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/今` | `ja-853b397708.opus` | 0.166 | いま | ima | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/仕事` | `ja-fdc87bbb46.opus` | 0.597 | しごと | shigoto | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/仮説` | `ja-02105226e0.opus` | 0.703 | かせつ | kasetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/仲裁` | `ja-c8dd656510.opus` | 0.694 | ちゅうさい | chuusai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/伏線` | `ja-f6f309d1f6.opus` | 0.589 | ふくせん | fukusen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/会計` | `ja-c9a1a0cc13.opus` | 0.871 | かいけい | kaikei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/会議` | `ja-be813a6387.opus` | 0.889 | かいぎ | kaigi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/住民` | `ja-e5a046ff5d.opus` | 0.562 | じゅうみん | juumin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/余裕` | `ja-d8b0d4c769.opus` | 0.364 | よゆう | yoyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/依存関係` | `ja-2506c854c5.opus` | 0.907 | いぞん かんけい† | izon kankei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/価格支配力` | `ja-8ca050e6eb.opus` | 1.220 | かかく しはい りょく† | kakaku shihai ryoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/便` | `ja-1ab14e617b.opus` | 0.208 | びん | bin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/保証` | `ja-5e472afcee.opus` | 0.555 | ほしょう | hoshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/保護` | `ja-580e68de71.opus` | 0.423 | ほご | hogo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/保険` | `ja-d1ec54e658.opus` | 0.529 | ほけん | hoken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/保障` | `ja-e5d2dd0aef.opus` | 0.525 | ほしょう | hoshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/信頼` | `ja-0d2c8e801d.opus` | 0.674 | しんらい | shinrai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/修辞` | `ja-83d18998ba.opus` | 0.350 | しゅうじ | shuuji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/修辞疑問` | `ja-408afce80c.opus` | 0.894 | しゅうじ ぎもん† | shuuji gimon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/倒置` | `ja-89421f2e34.opus` | 0.238 | とうち | touchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/値段` | `ja-d0c92590f1.opus` | 0.507 | ねだん | nedan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/倫理` | `ja-82347f247a.opus` | 0.482 | りんり | rinri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/健康` | `ja-8da1a7eb3f.opus` | 0.509 | けんこう | kenkou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/偶然` | `ja-da6d979f6a.opus` | 0.539 | ぐうぜん | guuzen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/傾向` | `ja-5e7753b6bf.opus` | 0.531 | けいこう | keikou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/兄` | `ja-5d361e534b.opus` | 0.300 | あに | ani | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/充電器` | `ja-4241f2827d.opus` | 0.778 | じゅうでんき | juudenki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/先生` | `ja-eb5dc44bd6.opus` | 0.625 | せんせい | sensei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/免責` | `ja-98f5f517d9.opus` | 0.685 | めんせき | menseki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/免責条項` | `ja-7cdf16bf19.opus` | 1.114 | めんせき じょうこう† | menseki joukou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/八時` | `ja-633efcfb9a.opus` | 0.920 | はち じ† | hachi ji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/公園` | `ja-219496bc97.opus` | 0.476 | こうえん | kouen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/公式声明` | `ja-11567c880c.opus` | 1.030 | — | — | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/公正` | `ja-2a990adc19.opus` | 0.622 | こうせい | kousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/共有` | `ja-fb473b9890.opus` | 0.629 | きょうゆう | kyouyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/共通点` | `ja-ed0d70396b.opus` | 0.817 | きょうつうてん | kyoutsuuten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/具体的` | `ja-5530c1ef8c.opus` | 0.789 | ぐたいてき | gutaiteki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/内省` | `ja-a42e7e33b1.opus` | 0.681 | ないせい | naisei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/内訳` | `ja-2463bd8eef.opus` | 0.791 | うちわけ | uchiwake | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/再検討` | `ja-295323d91f.opus` | 0.869 | さいけんとう | saikentou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/再現性` | `ja-05157db298.opus` | 0.920 | さいげんせい | saigensei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/冒険` | `ja-2e458d5a7e.opus` | 0.568 | ぼうけん | bouken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/冗談` | `ja-ff5c91e28c.opus` | 0.572 | じょうだん | joudan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/写真` | `ja-f7cfaf16a0.opus` | 0.511 | しゃしん | shashin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/処方箋` | `ja-44a4ca292d.opus` | 0.789 | しょほうせん | shohousen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/切符` | `ja-6d59fabccf.opus` | 0.513 | きっぷ | kippu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/判断` | `ja-82f1a6684f.opus` | 0.567 | はんだん | handan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/利点` | `ja-944efc3745.opus` | 0.474 | りてん | riten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/利益率` | `ja-8530b96e08.opus` | 0.740 | りえきりつ | riekiritsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/制約` | `ja-44c4591263.opus` | 0.755 | せいやく | seiyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/前提` | `ja-41c1674951.opus` | 0.614 | ぜんてい | zentei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/前置` | `ja-4d4ed14557.opus` | 0.568 | ぜんち | zenchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/劇場` | `ja-9830d5e506.opus` | 0.697 | げきじょう | gekijou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/労働協約` | `ja-ca52cde0a4.opus` | 1.080 | ろうどう きょうやく† | roudou kyouyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/労働組合` | `ja-83ef04698e.opus` | 1.026 | ろうどう くみあい† | roudou kumiai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/動議` | `ja-ae3fa9b9c3.opus` | 0.441 | どうぎ | dougi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/勤続年数` | `ja-d3b697387a.opus` | 1.075 | きんぞく ねんすう† | kinzoku nensuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/包帯` | `ja-6d737fa675.opus` | 0.592 | ほうたい | houtai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/医者` | `ja-c805619812.opus` | 0.179 | いしゃ | isha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/十` | `ja-a3e81ab0da.opus` | 0.280 | じゅう | juu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/十二時` | `ja-be810c6d3c.opus` | 0.715 | じゅうに じ† | juuni ji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/十時` | `ja-d5c5a372ed.opus` | 0.322 | じゅう じ† | juu ji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/千五百円` | `ja-4e9083d3e4.opus` | 1.065 | せんごひゃく えん† | sengohyaku en | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/千円` | `ja-b1d207bf7c.opus` | 0.579 | せん えん† | sen en | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/協力` | `ja-6e0fe19d82.opus` | 0.693 | きょうりょく | kyouryoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/博物館` | `ja-8bc55134c9.opus` | 0.859 | はくぶつかん | hakubutsukan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/博識` | `ja-2c5d1f36f1.opus` | 1.095 | はくしき | hakushiki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/卵` | `ja-b44fa8fd93.opus` | 0.510 | たまご | tamago | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/去年` | `ja-f8e4b03e5e.opus` | 0.535 | きょねん | kyonen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/参入障壁` | `ja-b61d3da41b.opus` | 1.154 | さんにゅう しょうへき† | sannyuu shouheki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/参加` | `ja-133711b143.opus` | 0.582 | さんか | sanka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/参加者` | `ja-9dca220eed.opus` | 0.729 | さんかしゃ | sankasha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/友達` | `ja-93dd90d7be.opus` | 0.722 | ともだち | tomodachi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/反対` | `ja-ec717f47d1.opus` | 0.602 | はんたい | hantai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/反復` | `ja-8112398039.opus` | 0.663 | はんぷく | hanpuku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/反論` | `ja-4e384d4db4.opus` | 0.567 | はんろん | hanron | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/反駁` | `ja-097956727d.opus` | 0.698 | はんばく | hanbaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/取材` | `ja-25f10a88dc.opus` | 0.476 | しゅざい | shuzai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/取締役会` | `ja-0541c43ade.opus` | 1.239 | とりしまりやくかい | torishimariyakukai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/受領確認` | `ja-c91eac71b1.opus` | 0.979 | じゅりょう かくにん† | juryou kakunin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/口調` | `ja-dbf30fb0aa.opus` | 0.410 | くちょう | kuchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/台所` | `ja-9129fcfca9.opus` | 0.735 | だいどころ | daidokoro | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/史料` | `ja-9cc1fc11c5.opus` | 0.525 | しりょう | shiryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/右` | `ja-bfca450f7d.opus` | 0.407 | みぎ | migi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/合図` | `ja-6ee3afd3d3.opus` | 0.552 | あいず | aizu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/合意` | `ja-efa448ab20.opus` | 0.469 | ごうい | goui | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/同僚` | `ja-dbd68ceb31.opus` | 0.591 | どうりょう | douryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/同意` | `ja-0bbe11209e.opus` | 0.345 | どうい | doui | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/名前` | `ja-808cafdce8.opus` | 0.580 | なまえ | namae | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/含蓄` | `ja-a459b56e5e.opus` | 0.671 | がんちく | ganchiku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/品質` | `ja-e71e39d2ec.opus` | 0.605 | ひんしつ | hinshitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/問題` | `ja-3fd81d0602.opus` | 0.571 | もんだい | mondai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/噂` | `ja-7a452a2bfb.opus` | 0.365 | うわさ | uwasa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/四半期` | `ja-46f38d73cb.opus` | 0.723 | しはんき | shihanki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/因果` | `ja-17914a78b5.opus` | 0.446 | いんが | inga | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/図書館` | `ja-7bcf49da75.opus` | 0.644 | としょかん | toshokan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/土曜日` | `ja-40e540bbfd.opus` | 0.602 | どようび | doyoubi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/地図` | `ja-60b376b9d8.opus` | 0.182 | ちず | chizu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/地域` | `ja-5ebd2f3b39.opus` | 0.550 | ちいき | chiiki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/基準` | `ja-288cb88d4c.opus` | 0.388 | きじゅん | kijun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/報告` | `ja-886bee653d.opus` | 0.637 | ほうこく | houkoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/報告書` | `ja-efdce52245.opus` | 0.793 | ほうこくしょ | houkokusho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/報連相` | `ja-db8375be31.opus` | 0.758 | ほうれんそう | hourensou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/場面` | `ja-eae362044a.opus` | 0.405 | ばめん | bamen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/壇上` | `ja-d0d85a1e1f.opus` | 0.566 | だんじょう | danjou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/声明` | `ja-a227faec35.opus` | 0.650 | せいめい | seimei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/売上` | `ja-06f7d86929.opus` | 0.753 | うりあげ | uriage | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/変動` | `ja-d781d76ee3.opus` | 0.499 | へんどう | hendou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/夏` | `ja-3dfaafc271.opus` | 0.545 | なつ | natsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/外出` | `ja-7ca2027a2e.opus` | 0.682 | がいしゅつ | gaishutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/外部依存` | `ja-96d477b4a5.opus` | 0.774 | そと ぶ いぞん† | soto bu izon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/外部性` | `ja-acbf9f4ae2.opus` | 0.707 | がいぶせい | gaibusei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/大切` | `ja-31ab725e62.opus` | 0.660 | たいせつ | taisetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/天気` | `ja-5264b0c04c.opus` | 0.501 | てんき | tenki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/失礼` | `ja-a5f6299bd2.opus` | 0.569 | しつれい | shitsurei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/契約` | `ja-f38a8f4ea4.opus` | 0.705 | けいやく | keiyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/契約違反` | `ja-14c8a2e5c7.opus` | 0.910 | けいやく いはん† | keiyaku ihan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/女友達` | `ja-1a01e17530.opus` | 1.024 | おんなともだち | onnatomodachi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/妥協` | `ja-872079bed2.opus` | 0.544 | だきょう | dakyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/妥当` | `ja-f692a6c94d.opus` | 0.457 | だとう | datou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/姉` | `ja-88e51c746a.opus` | 0.341 | あね | ane | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/委任` | `ja-1ca52e3057.opus` | 0.334 | いにん | inin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/婉曲` | `ja-fde5338920.opus` | 0.747 | えんきょく | enkyoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/嫌味` | `ja-f08c2d90c9.opus` | 0.607 | いやみ | iyami | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/学校` | `ja-3233f3f8b6.opus` | 0.507 | がっこう | gakkou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/学生` | `ja-306ab0a48a.opus` | 0.595 | がくせい | gakusei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/完了` | `ja-ce43f4bca9.opus` | 0.512 | かんりょう | kanryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/官僚制` | `ja-69408d4561.opus` | 0.774 | かんりょうせい | kanryousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/定規` | `ja-2cefbf34bb.opus` | 0.958 | じょうぎ | jougi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/実現` | `ja-de0401952d.opus` | 0.647 | じつげん | jitsugen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/実証` | `ja-fa3c852ae1.opus` | 0.530 | じっしょう | jisshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/家` | `ja-6217c66785.opus` | 0.152 | いえ | ie | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/家族` | `ja-6382c57b43.opus` | 0.573 | かぞく | kazoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/寓話` | `ja-272d1c17d9.opus` | 0.477 | ぐうわ | guuwa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/寝室` | `ja-65c4e11845.opus` | 0.633 | しんしつ | shinshitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/寡占` | `ja-e84cc147d0.opus` | 0.496 | かせん | kasen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/対句` | `ja-faca67b5a8.opus` | 0.525 | ついく | tsuiku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/対立的` | `ja-f205b1a6a1.opus` | 0.852 | たいりつ まと† | tairitsu mato | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/射程` | `ja-3e99a23d8a.opus` | 0.559 | しゃてい | shatei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/尊重` | `ja-5ce8711e5a.opus` | 0.642 | そんちょう | sonchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/導入` | `ja-6dea2cf68d.opus` | 0.567 | どうにゅう | dounyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/小道` | `ja-5b4ea89f4b.opus` | 0.377 | こみち | komichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/居間` | `ja-8f456af145.opus` | 0.144 | いま | ima | corto | ☐ ok · ☐ raro · ☐ silencio |
| `ja/展開` | `ja-aff3062841.opus` | 0.599 | てんかい | tenkai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/山` | `ja-9921ecdd0a.opus` | 0.231 | やま | yama | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/川` | `ja-2b34cc143c.opus` | 0.367 | かわ | kawa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/工房` | `ja-2c4b6bc511.opus` | 0.477 | こうぼう | koubou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/工程表` | `ja-401a8d6697.opus` | 0.808 | こうていひょう | kouteihyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/左` | `ja-726214f1f1.opus` | 0.516 | ひだり | hidari | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/市場` | `ja-a4a04f229a.opus` | 0.712 | しじょう | shijou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/市場占有率` | `ja-493d79d0c0.opus` | 1.332 | しじょう せんゆうりつ† | shijou sen'yuuritsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/市役所` | `ja-5ea8918c4d.opus` | 0.818 | しやくしょ | shiyakusho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/市民` | `ja-7fc732671e.opus` | 0.477 | しみん | shimin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/帽子` | `ja-753b5c7853.opus` | 0.573 | ぼうし | boushi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/広場` | `ja-3952f19655.opus` | 0.635 | ひろば | hiroba | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/店` | `ja-ac89fb76fc.opus` | 0.452 | みせ | mise | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/店員` | `ja-fb9a5be4de.opus` | 0.458 | てんいん | ten'in | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/延長` | `ja-a51ade8e21.opus` | 0.623 | えんちょう | enchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/建前` | `ja-cd1461791b.opus` | 0.611 | たてまえ | tatemae | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/建設的` | `ja-fa868fcc6a.opus` | 0.903 | けんせつてき | kensetsuteki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/引喩` | `ja-a12f97191b.opus` | 0.454 | いんゆ | in'yu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/引用` | `ja-f97ffc554a.opus` | 0.602 | いんよう | in'you | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/弱点` | `ja-f22089d21f.opus` | 0.606 | じゃくてん | jakuten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/強調` | `ja-80a5c4ced1.opus` | 0.654 | きょうちょう | kyouchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/当事者` | `ja-89847ba05c.opus` | 0.672 | とうじしゃ | toujisha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/影響` | `ja-871fdcf51e.opus` | 0.566 | えいきょう | eikyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/待合室` | `ja-b1d907bb54.opus` | 0.928 | まちあいしつ | machiaishitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/後悔` | `ja-aff64d04fb.opus` | 0.465 | こうかい | koukai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/従業員` | `ja-6c70ddf13d.opus` | 0.778 | じゅうぎょういん | juugyouin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/心配` | `ja-c4f0679747.opus` | 0.688 | しんぱい | shinpai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/必要` | `ja-c00b5cad43.opus` | 0.579 | ひつよう | hitsuyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/応募` | `ja-1062bdb0b2.opus` | 0.460 | おうぼ | oubo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/息子` | `ja-1eeee10663.opus` | 0.590 | むすこ | musuko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/情報源` | `ja-612ef15295.opus` | 0.788 | じょうほうげん | jouhougen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/意図` | `ja-250e6ca11c.opus` | 0.362 | いと | ito | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/意見` | `ja-9362e93ce8.opus` | 0.608 | いけん | iken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/態度` | `ja-ffd1a77683.opus` | 0.631 | たいど | taido | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/慢性` | `ja-7bc699ad69.opus` | 0.620 | まんせい | mansei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/慢性疾患` | `ja-cb5e7fa298.opus` | 1.053 | — | — | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/慣用句` | `ja-f75391c375.opus` | 0.700 | かんようく | kan'youku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/成果` | `ja-f0cfe9c947.opus` | 0.627 | せいか | seika | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/成果物` | `ja-f2e25be09f.opus` | 0.844 | せいかぶつ | seikabutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/成績` | `ja-cbe8866a83.opus` | 0.886 | せいせき | seiseki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/手紙` | `ja-90e8d61777.opus` | 0.494 | てがみ | tegami | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/批判` | `ja-4dc62ce80b.opus` | 0.463 | ひはん | hihan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/承認` | `ja-bc4275e22d.opus` | 0.639 | しょうにん | shounin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/技師` | `ja-88289b9b86.opus` | 0.338 | ぎし | gishi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/投票` | `ja-dfafdae916.opus` | 0.550 | とうひょう | touhyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/投薬量` | `ja-9be36bb71b.opus` | 0.857 | とうやく りょう† | touyaku ryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/投資` | `ja-1e536aeda3.opus` | 0.656 | とうし | toushi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/抜粋` | `ja-22df217966.opus` | 0.567 | ばっすい | bassui | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/抵触` | `ja-12493fbcac.opus` | 0.627 | ていしょく | teishoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/担当者` | `ja-ee25a24416.opus` | 0.713 | たんとうしゃ | tantousha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/拒絶` | `ja-54be5aed36.opus` | 0.630 | きょぜつ | kyozetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/拡散` | `ja-844f296964.opus` | 0.597 | かくさん | kakusan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/持続的` | `ja-0478a2e957.opus` | 0.855 | じぞくてき | jizokuteki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/挑戦` | `ja-20c03d2421.opus` | 0.599 | ちょうせん | chousen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/掃除` | `ja-872a4008a7.opus` | 0.393 | そうじ | souji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/推論` | `ja-001a01f3ea.opus` | 0.629 | すいろん | suiron | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/提出` | `ja-db5a4cbe67.opus` | 0.555 | ていしゅつ | teishutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/提案` | `ja-cd29155b1e.opus` | 0.426 | ていあん | teian | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/握手` | `ja-6d68135b7f.opus` | 0.401 | あくしゅ | akushu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/搭乗券` | `ja-3cd509b7cb.opus` | 0.754 | とうじょうけん | toujouken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/携帯電話` | `ja-8a230ed449.opus` | 0.945 | けいたい でんわ† | keitai denwa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/支援` | `ja-c3fa615c8b.opus` | 0.499 | しえん | shien | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/改善` | `ja-d64a8f9a42.opus` | 0.573 | かいぜん | kaizen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/救急車` | `ja-6633843a41.opus` | 1.198 | きゅうきゅうしゃ | kyuukyuusha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/教室` | `ja-d4e6476e7d.opus` | 0.625 | きょうしつ | kyoushitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/教育` | `ja-2ee100735c.opus` | 0.745 | きょういく | kyouiku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/教訓` | `ja-32da61e00a.opus` | 0.581 | きょうくん | kyoukun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/敬意` | `ja-ffdb7848c2.opus` | 0.245 | けいい | keii | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/敬語` | `ja-4f1dcf2c34.opus` | 0.469 | けいご | keigo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/数値` | `ja-c64fc99709.opus` | 0.309 | すうち | suuchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/数字` | `ja-db89672ef2.opus` | 0.357 | すうじ | suuji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/整合性` | `ja-527d13b10e.opus` | 0.846 | せいごうせい | seigousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/文体` | `ja-707ae54ba5.opus` | 0.572 | ぶんたい | buntai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/文化` | `ja-389d720359.opus` | 0.521 | ぶんか | bunka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/文脈` | `ja-f52e9e1d18.opus` | 0.644 | ぶんみゃく | bunmyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/料理` | `ja-22d2ca2f06.opus` | 0.495 | りょうり | ryouri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/料理人` | `ja-5ebfe989d3.opus` | 0.680 | りょうりにん | ryourinin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/施行` | `ja-f9aaa3543f.opus` | 0.728 | しこう | shikou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/旅行` | `ja-39281faedd.opus` | 0.563 | りょこう | ryokou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/明瞭` | `ja-1fce669ac9.opus` | 0.578 | めいりょう | meiryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/明確` | `ja-f83de26ced.opus` | 0.666 | めいかく | meikaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/映画` | `ja-ae038f4308.opus` | 0.393 | えいが | eiga | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/映画館` | `ja-744e18145a.opus` | 0.681 | えいがかん | eigakan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/春` | `ja-277890c3b9.opus` | 0.260 | はる | haru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/時制` | `ja-ed4c139800.opus` | 0.516 | じせい | jisei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/時系列` | `ja-f124422224.opus` | 0.785 | じけいれつ | jikeiretsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/時間` | `ja-f7ba288e8c.opus` | 0.457 | じかん | jikan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/暗示` | `ja-6e6178e0f9.opus` | 0.551 | あんじ | anji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/暗黙` | `ja-7021c2d732.opus` | 0.699 | あんもく | anmoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/暫定的` | `ja-aa402957f9.opus` | 0.917 | ざんていてき | zanteiteki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/曖昧` | `ja-bf15d749f4.opus` | 0.316 | あいまい | aimai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/更新` | `ja-a855a804c1.opus` | 0.781 | こうしん | koushin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/書面` | `ja-a2ddc4696c.opus` | 0.535 | しょめん | shomen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/書類` | `ja-6cac6bef4d.opus` | 0.525 | しょるい | shorui | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/最終承認` | `ja-f85dac4bb9.opus` | 1.066 | さいしゅう しょうにん† | saishuu shounin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/服` | `ja-702674cd33.opus` | 0.268 | ふく | fuku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/期限` | `ja-3ea688d63d.opus` | 0.455 | きげん | kigen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/未完了` | `ja-8833838510.opus` | 0.656 | み かんりょう† | mi kanryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/未来` | `ja-d5256e6134.opus` | 0.368 | みらい | mirai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/本` | `ja-0d60826a6f.opus` | 0.245 | ほん | hon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/本音` | `ja-4c355fc54b.opus` | 0.485 | ほんね | honne | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/机` | `ja-f9da95bd0a.opus` | 0.422 | つくえ | tsukue | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/条件` | `ja-cc11e4e755.opus` | 0.628 | じょうけん | jouken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/条例` | `ja-2122e4c86a.opus` | 0.577 | じょうれい | jourei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/条項` | `ja-2bae0ccc14.opus` | 0.577 | じょうこう | joukou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/来月` | `ja-420ab1b906.opus` | 0.679 | らいげつ | raigetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/果物` | `ja-19f1dd668c.opus` | 0.572 | くだもの | kudamono | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/核心` | `ja-5d9dfcd856.opus` | 0.556 | かくしん | kakushin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/根拠` | `ja-b92fce67f3.opus` | 0.736 | こんきょ | konkyo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/案件` | `ja-70c99518e3.opus` | 0.544 | あんけん | anken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/案内` | `ja-8d693df523.opus` | 0.429 | あんない | annai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/森` | `ja-af5ef45ca8.opus` | 0.207 | もり | mori | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/椅子` | `ja-2642513a85.opus` | 0.155 | いす | isu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/植物` | `ja-9255fd0236.opus` | 0.741 | しょくぶつ | shokubutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/検証` | `ja-94cecfc29b.opus` | 0.608 | けんしょう | kenshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/構成` | `ja-4b3f5b03ce.opus` | 0.655 | こうせい | kousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/標本` | `ja-4038096661.opus` | 0.574 | ひょうほん | hyouhon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/権利` | `ja-ce678b73a6.opus` | 0.526 | けんり | kenri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/権限` | `ja-e2accaef92.opus` | 0.555 | けんげん | kengen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/機会` | `ja-f2e91d6565.opus` | 0.734 | きかい | kikai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/欺瞞` | `ja-18ead188f4.opus` | 0.407 | ぎまん | giman | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/正当性` | `ja-3a3a153517.opus` | 0.821 | せいとうせい | seitousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/歴史` | `ja-5641dcc16d.opus` | 0.879 | れきし | rekishi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/比喩` | `ja-f21db2a792.opus` | 0.368 | ひゆ | hiyu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/水` | `ja-f78afd8cb4.opus` | 0.310 | みず | mizu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/決定` | `ja-19cbf30122.opus` | 0.536 | けってい | kettei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/決断` | `ja-32a0ad5525.opus` | 0.621 | けつだん | ketsudan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/沈黙` | `ja-ef030d6837.opus` | 0.663 | ちんもく | chinmoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/治療` | `ja-ddc778a9b9.opus` | 0.301 | ちりょう | chiryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/活動` | `ja-8e0b3c16b0.opus` | 0.548 | かつどう | katsudou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/消費者余剰` | `ja-8de94b3405.opus` | 1.147 | しょうひしゃ よじょう† | shouhisha yojou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/清潔` | `ja-61445164a0.opus` | 0.702 | せいけつ | seiketsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/湖` | `ja-5b52cbf40d.opus` | 0.759 | みずうみ | mizuumi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/満足度` | `ja-d394352d75.opus` | 0.807 | まんぞくど | manzokudo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/演説` | `ja-01f3e69f48.opus` | 0.621 | えんぜつ | enzetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/点` | `ja-222fab33e5.opus` | 0.279 | てん | ten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/無表情` | `ja-d5e6233937.opus` | 0.736 | むひょうじょう | muhyoujou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/焦点` | `ja-81f12778c7.opus` | 0.616 | しょうてん | shouten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/熱` | `ja-c03865ad23.opus` | 0.437 | ねつ | netsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/父` | `ja-a8ee276eed.opus` | 0.208 | ちち | chichi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/牛乳` | `ja-be835d9479.opus` | 0.643 | ぎゅうにゅう | gyuunyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/犬` | `ja-fbe0f8c7a7.opus` | 0.145 | いぬ | inu | corto | ☐ ok · ☐ raro · ☐ silencio |
| `ja/独占` | `ja-e728d61254.opus` | 0.574 | どくせん | dokusen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/独白` | `ja-35d7755294.opus` | 0.670 | どくはく | dokuhaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/猫` | `ja-2248d6b9bd.opus` | 0.526 | ねこ | neko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/猿` | `ja-cdb5c72f9a.opus` | 0.200 | さる | saru | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/現地` | `ja-8c26bd5f8b.opus` | 0.578 | げんち | genchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/理由` | `ja-5e6ea0c8a3.opus` | 0.404 | りゆう | riyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/環境` | `ja-96bee34c5d.opus` | 0.590 | かんきょう | kankyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/生活` | `ja-afcf1f03bd.opus` | 0.716 | せいかつ | seikatsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/田舎` | `ja-8e358086b0.opus` | 0.542 | いなか | inaka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/申請` | `ja-3c2fedd61c.opus` | 0.665 | しんせい | shinsei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/町内会` | `ja-e34e08aa27.opus` | 0.842 | ちょうないかい | chounaikai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/画面` | `ja-8374050621.opus` | 0.447 | がめん | gamen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/留保` | `ja-97fb1d87a3.opus` | 0.475 | りゅうほ | ryuuho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/疑問` | `ja-ad3b1c6223.opus` | 0.416 | ぎもん | gimon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/病院` | `ja-71a257bde4.opus` | 0.530 | びょういん | byouin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/症状` | `ja-0ca27cb203.opus` | 0.602 | しょうじょう | shoujou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/登場人物` | `ja-b062814908.opus` | 1.068 | とうじょう じんぶつ† | toujou jinbutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/皮相` | `ja-662c110a1b.opus` | 0.516 | ひそう | hisou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/皮肉` | `ja-66e9a077c9.opus` | 0.478 | ひにく | hiniku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/皮肉屋` | `ja-50e00d1382.opus` | 0.690 | ひにく や† | hiniku ya | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/監査` | `ja-4a70e544bf.opus` | 0.521 | かんさ | kansa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/監視` | `ja-da82dd5fa4.opus` | 0.509 | かんし | kanshi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/目標` | `ja-6dd260628d.opus` | 0.678 | もくひょう | mokuhyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/直訳` | `ja-e94ef1df6e.opus` | 0.703 | ちょくやく | chokuyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/相互` | `ja-54eb112b51.opus` | 0.571 | そうご | sougo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/相手` | `ja-b873118cf2.opus` | 0.486 | あいて | aite | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/相関` | `ja-c2c5d27590.opus` | 0.585 | そうかん | soukan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/省略` | `ja-bda770edfd.opus` | 0.687 | しょうりゃく | shouryaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/看護師` | `ja-7aac7fa41c.opus` | 0.635 | かんごし | kangoshi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/矛盾` | `ja-4a79358bda.opus` | 0.416 | むじゅん | mujun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/確認` | `ja-2431103e0c.opus` | 0.572 | かくにん | kakunin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/確認中` | `ja-a01b36ea4e.opus` | 0.829 | かくにん なか† | kakunin naka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/確認書` | `ja-fbf3c30322.opus` | 0.806 | かくにんしょ | kakuninsho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/示唆` | `ja-30ef7f2972.opus` | 0.430 | しさ | shisa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/祖父` | `ja-4b5a0c0093.opus` | 0.423 | そふ | sofu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/秋` | `ja-bdfb5c7716.opus` | 0.366 | あき | aki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/科学` | `ja-49bac1b347.opus` | 0.712 | かがく | kagaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/称賛` | `ja-e72c90c92a.opus` | 0.628 | しょうさん | shousan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/移行` | `ja-12a30a2b53.opus` | 0.699 | いこう | ikou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/空港` | `ja-9b7b599176.opus` | 0.492 | くうこう | kuukou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/窓` | `ja-0aa8cfd011.opus` | 0.428 | まど | mado | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/窓口` | `ja-af3880e9f4.opus` | 0.761 | まどぐち | madoguchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/立場` | `ja-a30ea92064.opus` | 0.578 | たちば | tachiba | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/節目` | `ja-be8eace0a7.opus` | 0.388 | ふしめ | fushime | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/範囲` | `ja-3cfa8029ac.opus` | 0.511 | はんい | han'i | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/簡単` | `ja-cf1a22df02.opus` | 0.537 | かんたん | kantan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/簡潔` | `ja-e2e6c5bdc4.opus` | 0.616 | かんけつ | kanketsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/約束` | `ja-01cabc3efb.opus` | 0.722 | やくそく | yakusoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/納品` | `ja-f6044fdd1b.opus` | 0.554 | のうひん | nouhin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/納期` | `ja-cb3ce101a5.opus` | 0.523 | のうき | nouki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/細部` | `ja-a3efabf210.opus` | 0.583 | さいぶ | saibu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/紹介状` | `ja-d8407e3d42.opus` | 0.890 | しょうかいじょう | shoukaijou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/経費` | `ja-0cbd09d025.opus` | 0.412 | けいひ | keihi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/経過観察` | `ja-076d60778a.opus` | 1.017 | けいか かんさつ† | keika kansatsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/経験` | `ja-2eee2d62f4.opus` | 0.560 | けいけん | keiken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/結局` | `ja-cb4d651649.opus` | 0.693 | けっきょく | kekkyoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/結束性` | `ja-42b601ba4e.opus` | 0.793 | けっそく せい† | kessoku sei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/結果` | `ja-abcedb0845.opus` | 0.628 | けっか | kekka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/結論` | `ja-9eee168e17.opus` | 0.598 | けつろん | ketsuron | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/給料` | `ja-b00e99c7e4.opus` | 0.513 | きゅうりょう | kyuuryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/統語` | `ja-beeacec54c.opus` | 0.510 | とうご | tougo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/綿` | `ja-60efbbb3a2.opus` | 0.292 | めん | men | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/緊張` | `ja-9edb76d353.opus` | 0.619 | きんちょう | kinchou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/緊張緩和` | `ja-8f6bd12cb7.opus` | 0.965 | きんちょう かんわ† | kinchou kanwa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/緊急` | `ja-eb8b8ec292.opus` | 0.594 | きんきゅう | kinkyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/緑` | `ja-7f879261a8.opus` | 0.542 | みどり | midori | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/緩和` | `ja-220e1b503a.opus` | 0.480 | かんわ | kanwa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/練習` | `ja-0797c1d82c.opus` | 0.627 | れんしゅう | renshuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/罰則` | `ja-ce9898e3c4.opus` | 0.700 | ばっそく | bassoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/署名` | `ja-06045b00a5.opus` | 0.511 | しょめい | shomei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/署名活動` | `ja-97bd3a3d03.opus` | 1.004 | しょめい かつどう† | shomei katsudou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/羊` | `ja-dbd2d10e28.opus` | 0.646 | ひつじ | hitsuji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/習慣` | `ja-20a9305431.opus` | 0.594 | しゅうかん | shuukan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/聴衆` | `ja-c17aad60ad.opus` | 0.614 | ちょうしゅう | choushuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/脆弱` | `ja-51e66cd04b.opus` | 0.644 | ぜいじゃく | zeijaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/脱線` | `ja-d9da05c1f2.opus` | 0.561 | だっせん | dassen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/腕` | `ja-fa64b0ee50.opus` | 0.336 | うで | ude | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/自律` | `ja-f531f15383.opus` | 0.665 | じりつ | jiritsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/自由` | `ja-389c8e3f6f.opus` | 0.329 | じゆう | jiyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/自転車` | `ja-f60c506d7b.opus` | 0.687 | じてんしゃ | jitensha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/花` | `ja-34bd12a004.opus` | 0.208 | はな | hana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/芸術` | `ja-d1bc19eed9.opus` | 0.665 | げいじゅつ | geijutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/苦情` | `ja-8bd432a8bb.opus` | 0.729 | くじょう | kujou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/荷物` | `ja-18d80d5dff.opus` | 0.618 | にもつ | nimotsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/薬` | `ja-683bb9abb8.opus` | 0.504 | くすり | kusuri | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/行動` | `ja-48415c3f8b.opus` | 0.492 | こうどう | koudou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/行間` | `ja-3eb7a06565.opus` | 0.669 | ぎょうかん | gyoukan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/表現` | `ja-b25eefab54.opus` | 0.573 | ひょうげん | hyougen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/裁量` | `ja-9a06acd036.opus` | 0.807 | さいりょう | sairyou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/補償` | `ja-e39d401236.opus` | 0.511 | ほしょう | hoshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/補助金` | `ja-e5303955be.opus` | 0.682 | ほじょきん | hojokin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/要件` | `ja-901374e020.opus` | 0.597 | ようけん | youken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/要点` | `ja-10e810273f.opus` | 0.586 | ようてん | youten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/要約` | `ja-9092b55e80.opus` | 0.650 | ようやく | youyaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/規制` | `ja-ba8722abff.opus` | 0.519 | きせい | kisei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/規則` | `ja-d46461f460.opus` | 0.661 | きそく | kisoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/規模` | `ja-f0a4432918.opus` | 0.500 | きぼ | kibo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/親切` | `ja-daaef2ea37.opus` | 0.707 | しんせつ | shinsetsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/角` | `ja-935bb3ebd3.opus` | 0.428 | かど | kado | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/解決` | `ja-bc33a44054.opus` | 0.658 | かいけつ | kaiketsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/解決策` | `ja-ec627b4120.opus` | 0.905 | かいけつさく | kaiketsusaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/解釈` | `ja-4d050f07f8.opus` | 0.773 | かいしゃく | kaishaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/解除` | `ja-cc20e41d25.opus` | 0.703 | かいじょ | kaijo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/解雇` | `ja-08c1f61b04.opus` | 0.676 | かいこ | kaiko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/言行一致` | `ja-b9cc6ac386.opus` | 0.967 | げんこう いっち† | genkou itchi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/計画` | `ja-ce5357be33.opus` | 0.671 | けいかく | keikaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/記事` | `ja-c89ea7666c.opus` | 0.232 | きじ | kiji | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/診断` | `ja-9878ecb031.opus` | 0.618 | しんだん | shindan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/証拠` | `ja-d863f8f4ae.opus` | 0.563 | しょうこ | shouko | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/証明書` | `ja-fde3451570.opus` | 0.881 | しょうめいしょ | shoumeisho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/証言` | `ja-2371fdc000.opus` | 0.584 | しょうげん | shougen | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/試験` | `ja-20f3b29e6d.opus` | 0.539 | しけん | shiken | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/詭弁` | `ja-1e73456123.opus` | 0.471 | きべん | kiben | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/誇張` | `ja-2e7383d283.opus` | 0.436 | こちょう | kochou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/語順` | `ja-79b98058f8.opus` | 0.404 | ごじゅん | gojun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/誤差` | `ja-f593b21dd7.opus` | 0.540 | ごさ | gosa | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/誤解` | `ja-b824fa6a11.opus` | 0.684 | ごかい | gokai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/説得` | `ja-ce283fd322.opus` | 0.693 | せっとく | settoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/説明` | `ja-72607b54ab.opus` | 0.652 | せつめい | setsumei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/説明責任` | `ja-e144469fce.opus` | 1.122 | せつめい せきにん† | setsumei sekinin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/読書` | `ja-a740dd8446.opus` | 0.611 | どくしょ | dokusho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/課題` | `ja-9e88907dda.opus` | 0.341 | かだい | kadai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/調停` | `ja-4ada2f2617.opus` | 0.543 | ちょうてい | choutei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/調整` | `ja-54c5b87acf.opus` | 0.695 | ちょうせい | chousei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/論争` | `ja-29149a5cce.opus` | 0.546 | ろんそう | ronsou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/論点` | `ja-a6d788ad47.opus` | 0.598 | ろんてん | ronten | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/論証` | `ja-cdf142a5dc.opus` | 0.593 | ろんしょう | ronshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/議事録` | `ja-10e05d3a80.opus` | 0.970 | ぎじろく | gijiroku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/議題` | `ja-c16608d0d8.opus` | 0.495 | ぎだい | gidai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/譲歩` | `ja-9a05532ee5.opus` | 0.674 | じょうほ | jouho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/象` | `ja-ae453f3dbe.opus` | 0.239 | ぞう | zou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/責任` | `ja-7f5f66bd1c.opus` | 0.709 | せきにん | sekinin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/責任回避` | `ja-2d66ca137c.opus` | 1.076 | せきにん かいひ† | sekinin kaihi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/賛同` | `ja-816adc5d05.opus` | 0.622 | さんどう | sandou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/賛成` | `ja-cd7b9a6dfc.opus` | 0.652 | さんせい | sansei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/質問` | `ja-5815319d74.opus` | 0.601 | しつもん | shitsumon | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/赤` | `ja-165fd8e697.opus` | 0.374 | あか | aka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/超過` | `ja-5bb8308ad4.opus` | 0.550 | ちょうか | chouka | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/足` | `ja-4f21b2faad.opus` | 0.182 | あし | ashi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/車` | `ja-09ff73b6ae.opus` | 0.448 | くるま | kuruma | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/転機` | `ja-d320367f1f.opus` | 0.530 | てんき | tenki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/近所` | `ja-79d4079653.opus` | 0.677 | きんじょ | kinjo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/返金` | `ja-42b7924a02.opus` | 0.620 | へんきん | henkin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/迷惑` | `ja-3b095c82f8.opus` | 0.617 | めいわく | meiwaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/退職勧奨` | `ja-490b49661c.opus` | 1.185 | たいしょく かんしょう† | taishoku kanshou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/透明性` | `ja-37581ff2ad.opus` | 0.777 | とうめいせい | toumeisei | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/進捗` | `ja-e6e81423dd.opus` | 0.794 | しんちょく | shinchoku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/進行` | `ja-76f6303646.opus` | 0.778 | しんこう | shinkou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/遅延` | `ja-212d21fa62.opus` | 0.367 | ちえん | chien | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/運転手` | `ja-2fbf274372.opus` | 0.709 | うんてんしゅ | untenshu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/道` | `ja-c06fb7c2ab.opus` | 0.190 | みち | michi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/違反` | `ja-be83e996cf.opus` | 0.396 | いはん | ihan | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/遡及` | `ja-847f652669.opus` | 0.584 | そきゅう | sokyuu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/遵守` | `ja-c86b1c5996.opus` | 0.731 | じゅんしゅ | junshu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/選択肢` | `ja-b248f682b0.opus` | 0.825 | せんたくし | sentakushi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/部屋` | `ja-0373118548.opus` | 0.193 | へや | heya | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/部署` | `ja-8512989d78.opus` | 0.445 | ぶしょ | busho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/配分` | `ja-67e82feb97.opus` | 0.619 | はいぶん | haibun | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/配慮` | `ja-a20e940386.opus` | 0.460 | はいりょ | hairyo | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/量` | `ja-4dfd353517.opus` | 0.264 | りょう | ryou | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/金曜日` | `ja-b9752acd04.opus` | 0.691 | きんようび | kin'youbi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/鉛筆` | `ja-272dd0ee08.opus` | 0.675 | えんぴつ | enpitsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/錠剤` | `ja-393bf1b74c.opus` | 0.631 | じょうざい | jouzai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/鍵` | `ja-880e72f060.opus` | 0.458 | かぎ | kagi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/閉会` | `ja-91ec8b2db6.opus` | 0.564 | へいかい | heikai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/開始` | `ja-f4bb5a38a7.opus` | 0.773 | かいし | kaishi | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/関係者` | `ja-2c14359b11.opus` | 0.777 | かんけいしゃ | kankeisha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/関心` | `ja-19fe7d2baa.opus` | 0.610 | かんしん | kanshin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/防御的` | `ja-bc713e420b.opus` | 0.846 | ぼうぎょ まと† | bougyo mato | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/限界` | `ja-afd53df259.opus` | 0.597 | げんかい | genkai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/隣人` | `ja-540c8036bb.opus` | 0.626 | りんじん | rinjin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/雨` | `ja-09c329a1de.opus` | 0.197 | あめ | ame | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/電車` | `ja-6747649436.opus` | 0.508 | でんしゃ | densha | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/面会` | `ja-ea15f20e79.opus` | 0.580 | めんかい | menkai | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/革新` | `ja-c722a1f966.opus` | 0.525 | かくしん | kakushin | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/靴` | `ja-369e0852eb.opus` | 0.254 | くつ | kutsu | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/音楽` | `ja-573e061d8e.opus` | 0.569 | おんがく | ongaku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/領収書` | `ja-1a5637809c.opus` | 0.782 | りょうしゅうしょ | ryoushuusho | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/頭` | `ja-87af7d1fc3.opus` | 0.469 | あたま | atama | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/飛行機` | `ja-eb805b4f53.opus` | 0.791 | ひこうき | hikouki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/馬` | `ja-cd0d06976f.opus` | 0.171 | うま | uma | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/駅` | `ja-151806a32b.opus` | 0.545 | えき | eki | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/髪` | `ja-7277837cef.opus` | 0.247 | かみ | kami | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/魚` | `ja-8d25414ca9.opus` | 0.588 | さかな | sakana | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/鳥` | `ja-f843f3a159.opus` | 0.450 | とり | tori | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/鶏肉` | `ja-c2c64c08d4.opus` | 0.562 | けいにく | keiniku | — | ☐ ok · ☐ raro · ☐ silencio |
| `ja/黒` | `ja-5b5db76b1c.opus` | 0.509 | くろ | kuro | — | ☐ ok · ☐ raro · ☐ silencio |

## Cómo escuchar en lote

### Escritorio (`ffplay`)

```bash
# Un clip concreto
ffplay -autoexit -nodisp -loglevel quiet \
  content/content-es-ja/src/main/assets/pronunciations/ja/ja-4cc59ba779.opus

# Todos seguidos (Ctrl+C para parar); imprime el archivo antes de sonar
for f in content/content-es-ja/src/main/assets/pronunciations/ja/*.opus; do
  echo "$f"
  ffplay -autoexit -nodisp -loglevel quiet "$f"
done
```

### Dispositivo Android (`adb`)

```bash
adb push content/content-es-ja/src/main/assets/pronunciations/ja \
  /sdcard/Music/linguago-ja

# Un clip concreto (depende del reproductor instalado)
adb shell am start -a android.intent.action.VIEW \
  -d "file:///sdcard/Music/linguago-ja/ja-4cc59ba779.opus" -t audio/ogg
```

Después abre la carpeta `linguago-ja` con cualquier reproductor del
dispositivo y ve marcando la tabla.

## Qué hacer con los clips marcados

- **ok**: nada; la fila queda como evidencia de escucha.
- **raro** (lectura incorrecta, corte, ruido, voz poco natural): revisa
  la lectura de la superficie en `es-ja-readings.json` (override exacto
  si hace falta) y regenera solo esa clave:

  ```bash
  python3 tools/tts/generate_ja_clips.py --keys "<clave>" \
      --lexicon content/content-es-ja/src/main/assets/lexicon/es-ja.json \
      --readings content/content-es-ja/src/main/assets/lexicon/es-ja-readings.json \
      --out content/content-es-ja/src/main/assets/pronunciations \
      --melotts-dir MeloTTS --checkpoint <checkpoint.pth>
  ```

- **silencio**: regenera la clave; si el silencio persiste, déjala sin
  clip: en runtime suena el TTS del sistema.
- Si el script reporta un **hash fallido**, el manifiesto y los clips no
  se corresponden: vuelve a generar el manifiesto con
  `generate_ja_clips.py` (no edites hashes a mano).
- Este documento se regenera por completo: anota los resultados de
  escucha en el PR o issue antes de volver a ejecutar el QA.
