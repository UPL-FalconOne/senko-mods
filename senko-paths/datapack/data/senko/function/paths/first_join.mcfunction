scoreboard players set @s senko.path 0
tellraw @s ["",{"text":"[Zaibatsu Registrar] ","color":"aqua"},{"text": "Welcome to Senkō Bay. Pick your path: ", "color": "gray"},{"text": "[Choose a path]", "color": "gold", "bold": true, "click_event": {"action": "run_command", "command": "/trigger senko_path"}, "hover_event": {"action": "show_text", "value": "Open the path list"}}]
