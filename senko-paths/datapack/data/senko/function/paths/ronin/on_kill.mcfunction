advancement revoke @s only senko:paths/ronin_kill
execute unless entity @s[tag=senko.kill_switch] run return 0
effect give @s minecraft:speed 4 0
effect give @s minecraft:regeneration 4 0
