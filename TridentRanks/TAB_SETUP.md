# TAB Placeholder Setup (TridentRanks)

TridentRanks now exposes TAB-facing placeholders through PlaceholderAPI only.
TAB should consume these placeholders in its own config (tablist, nametag, chat, belowname).

## Available placeholders

- `%trident_rank_icon%` → active rank icon glyph/string
- `%trident_rank_logo%` → active rank logo glyph/string
- `%trident_leaderboard_suffix%` → active leaderboard suffix (Top 1/2/3 tag), or empty
- `%trident_title%` → active title display, or empty

## TAB example snippets

```yaml
# nametag
name-tag-prefix: "%trident_rank_logo% %trident_title% %trident_leaderboard_suffix%"
```

```yaml
# tablist display
name-formatting: "%trident_rank_icon% %player%"
```

```yaml
# chat format
chat-format: "%trident_rank_icon% %trident_title% %player% &7» &f%message%"
```
