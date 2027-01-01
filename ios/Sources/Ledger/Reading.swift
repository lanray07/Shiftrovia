import Foundation

struct SlipLine: Equatable, Sendable {
    let text: String
    var page = 1
    var confidence: Float?
    var columns: [SlipCell] = []
}

struct SlipCell: Equatable, Sendable {
    let text: String
    let center: Double
}

struct SlipCandidate: Identifiable {
    let id: Int
    let key: Field
    let line: SlipLine
    let value: Decimal?
    var issue: String?
    var usable: Decimal? { issue == nil ? value : nil }
}

struct Reading {
    var candidates = [SlipCandidate]()
    var conflicts = Set<String>()
    var excluded = 0
    var suggestions: Values {
        guard conflicts.isEmpty else { return [:] }
        var result = Values()
        for c in candidates { if let value = c.usable { result[c.key] = value } }
        return result
    }

    private static let aliases: [Field:[String]] = [
        .regular_hours:["regular hours","basic hours","ordinary hours","normal hours","heures normales","horas ordinarias"],
        .overtime_hours:["overtime hours","ot hours","heures supplémentaires","horas extra","überstunden"],
        .basic_pay:["basic pay","base pay","regular pay","ordinary pay","salaire de base","salario base","grundlohn"],
        .overtime_pay:["overtime pay","ot pay","overtime earnings","pago de horas extra"],
        .allowances:["allowances","total allowances","shift allowances","primes","zulagen","complementos"],
        .bonuses:["bonuses","bonus","total bonuses"],
        .adjustments:["adjustments","adjustment","pay adjustments"],
        .gross:["gross pay","gross earnings","total gross pay","gross salary","gross","total gross","brut","salaire brut","total brut","salario bruto","total devengado","bruttolohn","gesamtbrutto","retribuzione lorda","salário bruto","支給合計","総支給額","إجمالي الأجر"],
        .deductions:["deductions","total deductions","total déductions","total deducciones","abzüge"],
        .net:["net pay","take home pay","net salary","net","net à payer","líquido a percibir","salario neto","nettolohn","nettoauszahlung","差引支給額"]
    ]
    private static let cumulative = ["ytd","y.t.d","year to date","year-to-date","cumulative","cumul","acumulado","jahressumme","jahreswert","progressivo","累計","التراكمي","acumulada","narastająco","tot vandaag","누계","年累计","年累計"]
    private static let current = ["current period","this period","current pay period","pay this period","période en cours","periodo actual","este período","aktueller zeitraum"]
    private static func clean(_ text:String) -> String {
        text.lowercased().replacingOccurrences(of:"：",with:":")
            .replacingOccurrences(of:"\u{200f}",with:"").replacingOccurrences(of:"\u{200e}",with:"")
            .split(whereSeparator:\.isWhitespace).joined(separator:" ")
    }

    init(lines:[SlipLine], labels:[Field:String], job:Job, locale:Locale, period:Period? = nil, calendar:Calendar = .current) {
        var names = Self.aliases
        for (key,label) in labels where !label.isEmpty && label != "—" { names[key,default:[]].append(Self.clean(label)) }
        let lookup = names.flatMap { key,labels in Set(labels).map { ($0,key) } }.sorted { $0.0.count > $1.0.count }
        let texts = lines.map { Self.clean($0.text) }
        let mixed = texts.contains { s in Self.cumulative.contains(where:s.contains) }
        var scope = false
        var currentColumn: Int?
        var anchors = [Double]()
        var previous = 0
        var seen = [Field:Int]()
        let trim = CharacterSet(charactersIn:" :|")
        for (index,line) in lines.enumerated() {
            if line.page != previous { scope = false; currentColumn = nil; previous = line.page }
            var text = texts[index]
            guard !text.isEmpty else { continue }
            // A separated table is usable only with an unambiguous column header.
            let positions = line.columns.map(\.center)
            let spatial = positions.count == 3 && positions[1] - positions[0] > 0.09 && positions[2] - positions[1] > 0.09
            let cells = spatial ? line.columns.map { Self.clean($0.text) } : line.text.replacingOccurrences(of:"\t",with:"|")
                .components(separatedBy:"|").map(Self.clean)
            if Self.cumulative.contains(where:text.contains) {
                currentColumn = nil
                anchors = spatial ? positions : []
                if cells.count == 3, (line.confidence ?? 1) >= 0.85 {
                    let currentFields = ["current","period"] + Self.current
                    if currentFields.contains(cells[1]),Self.cumulative.contains(cells[2]) { currentColumn = 1 }
                    if currentFields.contains(cells[2]),Self.cumulative.contains(cells[1]) { currentColumn = 2 }
                }
                excluded += 1
                scope = false
                continue
            }
            if text.hasPrefix("employer:"), String(text.dropFirst(9)).trimmingCharacters(in:.whitespaces) != Self.clean(job.name) {
                conflicts.insert("employer_mismatch")
            }
            if text.hasPrefix("currency:"), text.dropFirst(9).trimmingCharacters(in:.whitespaces).uppercased() != job.currency {
                conflicts.insert("currency_mismatch")
            }
            if text.hasPrefix("pay period:"), let period {
                let dates = text.split(whereSeparator:\.isWhitespace).filter { $0.count == 10 && $0.contains("-") }
                let formatter = DateFormatter()
                formatter.locale = Locale(identifier:"en_US_POSIX")
                formatter.calendar = Calendar(identifier:.gregorian)
                formatter.timeZone = calendar.timeZone
                formatter.dateFormat = "yyyy-MM-dd"
                let expected = [formatter.string(from:period.from),formatter.string(from:period.until.addingTimeInterval(-1))]
                if dates.map(String.init) != expected { conflicts.insert("period_mismatch") }
            }
            var marked = false
            let aligned = anchors.isEmpty ? !spatial : (spatial &&
                abs(anchors[1] - positions[1]) < 0.045 && abs(anchors[2] - positions[2]) < 0.045)
            if let column = currentColumn, cells.count == 3, aligned {
                text = cells[0] + ": " + cells[column]
                marked = true
            } else if currentColumn != nil { currentColumn = nil }
            for tag in Self.current {
                if text.trimmingCharacters(in:trim) == tag { scope = (line.confidence ?? 1) >= 0.85; text = ""; break }
                if text.hasPrefix(tag + ":") || text.hasPrefix(tag + " ") {
                    text = String(text.dropFirst(tag.count)).trimmingCharacters(in:trim)
                    marked = true
                    break
                }
            }
            guard let (name,key) = lookup.first(where:{ text == $0.0 || text.hasPrefix($0.0 + ":") || text.hasPrefix($0.0 + " ") || text.hasPrefix($0.0 + "|") }) else { continue }
            if mixed && !scope && !marked { excluded += 1; continue }
            let raw = String(text.dropFirst(name.count)).trimmingCharacters(in:trim)
            var issue: String?
            let n = Self.amount(raw,key:key,job:job,locale:locale,issue:&issue)
            if issue == "currency_mismatch" { conflicts.insert("currency_mismatch") }
            if let confidence = line.confidence, confidence < 0.85 { issue = "ocr_uncertain" }
            if let first = seen[key] {
                candidates[first].issue = "ocr_duplicate"
                issue = "ocr_duplicate"
            } else { seen[key] = candidates.count }
            if lookup.contains(where:{ $0.0 == name && $0.1 != key }) { issue = "ocr_uncertain" }
            candidates.append(SlipCandidate(id:index,key:key,line:line,value:n,issue:issue))
        }
    }

    private static func amount(_ raw:String,key:Field,job:Job,locale:Locale,issue:inout String?) -> Decimal? {
        issue = "ocr_uncertain"
        guard !raw.isEmpty, raw.count < 50 else { return nil }
        var s = raw.uppercased().replacingOccurrences(of:"−",with:"-")
        let bracket = s.hasPrefix("(") && s.hasSuffix(")")
        if bracket { s = String(s.dropFirst().dropLast()).trimmingCharacters(in:.whitespaces) }
        let minus = s.hasPrefix("-")
        if minus { s.removeFirst() }
        let symbols = ["£":"GBP","€":"EUR","₹":"INR","₩":"KRW","US$":"USD","CA$":"CAD","A$":"AUD","R$":"BRL"]
        if let token = symbols.keys.sorted(by:{ $0.count > $1.count }).first(where:{s.hasPrefix($0) || s.hasSuffix($0)}) {
            guard !key.hours, symbols[token] == job.currency else { issue = "currency_mismatch"; return nil }
            s = String(s.hasPrefix(token) ? s.dropFirst(token.count) : s.dropLast(token.count))
        } else {
            for token in [String(s.prefix(3)),String(s.suffix(3))] where Locale.commonISOCurrencyCodes.contains(token) {
                guard !key.hours, token == job.currency else { issue = "currency_mismatch"; return nil }
                s = String(s.hasPrefix(token) ? s.dropFirst(3) : s.dropLast(3))
                break
            }
        }
        s = s.trimmingCharacters(in:.whitespaces)
        if bracket && minus { return nil }
        let negative = bracket || minus
        if negative && key != .adjustments { return nil }
        let separator = locale.decimalSeparator ?? "."
        let grouping = (locale.groupingSeparator ?? ",").replacingOccurrences(of:"\u{202f}",with:" ").replacingOccurrences(of:"\u{a0}",with:" ")
        let parts = s.components(separatedBy:separator)
        guard (1...2).contains(parts.count), !parts[0].isEmpty else { return nil }
        let groups = parts[0].components(separatedBy:grouping)
        if groups.count > 1 {
            guard parts.count == 2, (1...3).contains(groups[0].count), groups.dropFirst().allSatisfy({ $0.count == 3 }) else { return nil }
        }
        let tokens = groups + Array(parts.dropFirst())
        guard tokens.allSatisfy({ !$0.isEmpty && $0.unicodeScalars.allSatisfy(CharacterSet.decimalDigits.contains) }) else { return nil }
        if parts.count == 2 {
            guard parts[1].count <= (key.hours ? 8 : job.digits), parts[1].count != 3 || (!key.hours && job.digits == 3) else { return nil }
        }
        let normalized = groups.joined() + (parts.count == 2 ? "." + parts[1] : "")
        guard let value = try? Decimal.input(normalized,locale:Locale(identifier:"en_US_POSIX")) else { return nil }
        issue = nil
        return negative ? -value : value
    }
    static func suggestions(_ text:String,labels:[Field:String],locale:Locale) -> Values {
        Reading(lines:text.components(separatedBy:.newlines).map { SlipLine(text:$0) },labels:labels,job:Job(name:"",currency:"GBP",rate:nil),locale:locale).suggestions
    }
}
