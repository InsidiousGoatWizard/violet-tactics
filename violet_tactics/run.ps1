Push-Location -LiteralPath $PSScriptRoot
try {
    mvn clean javafx:run
}
finally {
    Pop-Location
}