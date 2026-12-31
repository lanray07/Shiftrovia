#if DEBUG && targetEnvironment(simulator)
import Foundation
extension Store {
    var fixture: Bool { ProcessInfo.processInfo.arguments.contains("-fictionalPayroll") }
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
        selected = job.id
        save { $0 = Book(jobs:[job],shifts:shifts) }
    }
}
#endif
