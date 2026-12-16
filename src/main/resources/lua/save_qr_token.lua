-- Un seul token actif par uid : remplace tout token precedent.
-- KEYS[1] = clé nouveau token ; KEYS[2] = index uid ; ARGV[1] = json ; ARGV[2] = ttl ms ; ARGV[3] = token value
local old = redis.call('GET', KEYS[2])
if old then redis.call('DEL', 'qr:token:' .. old) end
redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
redis.call('SET', KEYS[2], ARGV[3], 'PX', ARGV[2])
return 'ok'
