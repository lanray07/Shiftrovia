#if DEBUG && targetEnvironment(simulator)
import Foundation
extension Store {
    var fixture: Bool { ProcessInfo.processInfo.arguments.contains("-fictionalPayroll") }
    var capture: String? {
        let args = ProcessInfo.processInfo.arguments
        guard fixture, let i = args.firstIndex(of:"-capture"), i+1 < args.count else { return nil }
        return args[i+1]
    }
    func seed() {
        let job = Job(name:"Harbour Studio",currency:"GBP",rate:20)
        let cal = Calendar.current
        let start = cal.date(from:DateComponents(year:2025,month:9,day:1,hour:8))!
        let bounds = cal.dateInterval(of:.month,for:start)!
        from = bounds.start
        until = bounds.end
        var shifts = [Shift]()
        for day in 0..<10 {
            let a = cal.date(byAdding:.day,value:day,to:start)!
            let end = cal.date(byAdding:.hour,value:day == 9 ? 9 : 8,to:a)!
            var s = Shift(job:job.id,start:a,end:end,rate:20,completed:true)
            s.fixed = 22
            if day == 9 { s.overtime = 60 }
            shifts.append(s)
        }
        if capture != nil {
            let next = cal.date(byAdding:.day,value:1,to:cal.startOfDay(for:Date()))!.addingTimeInterval(28800)
            for offset in [0,2,3,5] {
                let date = cal.date(byAdding:.day,value:offset,to:next)!
                shifts.append(Shift(job:job.id,start:date,end:date.addingTimeInterval(28800),rate:job.rate))
            }
        }
        selected = job.id
        save { $0 = Book(jobs:[job],shifts:shifts) }
        if capture != nil, let e = estimate {
            let actual: Values = [.regular_hours:80,.overtime_hours:1,.basic_pay:1600,.overtime_pay:30,.allowances:160,.adjustments:0,.bonuses:0,.gross:1790]
            if let snap = try? Snapshot(e,slip:e.period,actual:actual,confirmed:true) {
                save { $0.history.append(snap) }
            }
        }
    }
}
#endif
