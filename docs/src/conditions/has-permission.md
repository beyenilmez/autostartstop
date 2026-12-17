# has_permission Condition

Checks if a player has a permission on the proxy.

## Configuration

```{ .yaml }
conditions:
  mode: all
  checks:
    - has_permission:
        player: ${connection.player}     # Player to check (required)
        permission: autostartstop.start  # Permission to check (required)
        invert: false                    # Optional: Invert the result (default: false)
```

## Configuration fields

| Field | Default | Description |
|-------|---------|-------------|
| `player` | - | Player name, UUID, or variable resolving to a single player (required) |
| `permission` | - | Permission to check. Supports variables (required) |
| `invert` | `false` | If `true`, negates the condition result |

!!! note "Permission evaluation"
    Set up the permission on your Velocity proxy. Permissions granted only on a backend server do not apply to this check.

    The check returns `false` if the player cannot be found, the permission is empty, or a variable in the permission has no value. With `invert: true`, these results become `true`, just as they do when the player lacks the permission.

## Example

```{ .yaml }
rules:
  staff_server_access:
    triggers:
      - connection:
          server_list:
            mode: whitelist
            servers: [staff]
          deny_connection: true
    action:
      - if:
          mode: all
          checks:
            - has_permission:
                player: ${connection.player}
                permission: network.staff
          then:
            - allow_connection:
          else:
            - disconnect:
                player: ${connection.player}
                reason: "<red>You don't have permission to join the staff server."
```
