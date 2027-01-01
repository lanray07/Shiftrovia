import Foundation
let languages = ["en-GB","en-US","en-AU","es-ES","es-419","fr-FR","fr-CA","de-DE","it-IT","pt-BR","pt-PT","nl-NL","pl-PL","sv-SE","ja-JP","hi-IN","ar","tr-TR","id-ID","ko","zh-Hans","zh-Hant"]
func t(_ key: String) -> String {
    let code = UserDefaults.standard.string(forKey:"language") ?? ""
    let bundle = code.isEmpty ? Bundle.main : (Bundle.main.path(forResource:code,ofType:"lproj").flatMap(Bundle.init(path:)) ?? Bundle.main)
    let value = bundle.localizedString(forKey:key,value:nil,table:nil)
    return value == key && key != "minutes" ? "—" : value
}
