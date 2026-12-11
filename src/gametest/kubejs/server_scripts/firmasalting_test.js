// Test script for the KubeJS GameTest (gradlew runGameTestServer -PwithKubeJS copies it into run-gametest/kubejs).
ServerEvents.recipes(event => {
  // schema: ingredient, salt?, itemsPerSalt?, duration?, trait?
  event.recipes.firmasalting.salt_curing('tfc:food/cooked_cod', '#firmasalting:curing_salt', 4, 10)
})

FirmaSaltingEvents.cured(e => {
  if (e.input.id == 'tfc:food/chicken') e.cancel()
  if (e.input.id == 'tfc:food/mutton') e.setOutput(Item.of('minecraft:bone', 1))
})

FirmaSaltingEvents.sealed(e => {
  if (e.level.getBlockState(e.pos.below()).block.id == 'minecraft:gold_block') {
    e.setMessage('No curing on gold')
    e.cancel()
  }
  if (e.level.getBlockState(e.pos.below()).block.id == 'minecraft:iron_block') e.setHours(5)
})

console.info('firmasalting binding: modifier=' + FirmaSalting.modifier())
