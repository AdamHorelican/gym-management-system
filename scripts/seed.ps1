# Adds demo data through the API gateway: class types, trainers, members, one week of classes
# (Monday to Sunday of next week), bookings, a full class with a waiting list and workout plans.
# All services and the gateway must be running. Running it again skips what already exists.
# It prints nothing but errors and one line at the end.
#
#   powershell -ExecutionPolicy Bypass -File scripts\seed.ps1
#
# The script asks for the admin password and for one password that all demo accounts get.

param(
    [string]$GatewayUrl = "http://localhost:8080",
    [string]$AdminEmail = "admin@example.com",
    [Parameter(Mandatory = $true)][string]$AdminPassword,
    [Parameter(Mandatory = $true)][string]$UserPassword
)

$ErrorActionPreference = "Stop"

function Invoke-Api([string]$Method, [string]$Path, [string]$Token, $Body = $null) {
    $request = @{ Method = $Method; Uri = "$GatewayUrl/api/v1$Path"; Headers = @{} }
    if ($Token) { $request.Headers.Authorization = "Bearer $Token" }
    if ($null -ne $Body) {
        $request.Body = $Body | ConvertTo-Json -Depth 5
        $request.ContentType = "application/json"
    }
    try {
        # assigned first: Windows PowerShell 5.1 returns a JSON array as one object otherwise
        $result = Invoke-RestMethod @request
    } catch {
        $message = $_.Exception.Message
        $text = $null
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) {
            $text = $_.ErrorDetails.Message
        } elseif ($_.Exception.Response -and $_.Exception.Response.GetResponseStream) {
            # Windows PowerShell 5.1 keeps the gateway's error body in the response stream
            $text = (New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd()
        }
        if ($text) {
            try { $message = ($text | ConvertFrom-Json).message } catch { }
        }
        throw "$Method $Path failed: $message"
    }
    return $result
}

function Login([string]$Email, [string]$Password) {
    return (Invoke-Api POST "/auth/login" $null @{ email = $Email; password = $Password }).token
}

$admin = Login $AdminEmail $AdminPassword

# the classes are next week (Monday to Sunday), so they are never in the past and members can book them
$today = (Get-Date).Date
$daysToMonday = (8 - [int]$today.DayOfWeek) % 7
if ($daysToMonday -eq 0) { $daysToMonday = 7 }
$monday = $today.AddDays($daysToMonday)
function Day([int]$offset) { return $monday.AddDays($offset).ToString("yyyy-MM-dd") }
function MonthsFromToday([int]$months) { return $today.AddMonths($months).ToString("yyyy-MM-dd") }

# class types
$typeIds = @{}
$existingTypes = @(Invoke-Api GET "/class-types/all" $admin)
foreach ($t in @(
        @{ name = "Yoga"; description = "Calm flow for mobility, balance and breathing." },
        @{ name = "Spinning"; description = "High-energy indoor cycling to music." },
        @{ name = "Strength"; description = "Full-body strength training with free weights." })) {
    $found = $existingTypes | Where-Object { $_.name -eq $t.name } | Select-Object -First 1
    $typeIds[$t.name] = if ($found) { $found.id } else { (Invoke-Api POST "/class-types" $admin $t).id }
}

# trainers and members
$userIds = @{}
$existingUsers = @(Invoke-Api GET "/users/all" $admin)
$accounts = @(
    @{ role = "TRAINER"; name = "Mikkel Hansen"; email = "mikkel.hansen@example.com"; phone = "20112233" },
    @{ role = "TRAINER"; name = "Sofie Larsen"; email = "sofie.larsen@example.com"; phone = "20445566" },
    @{ role = "MEMBER"; name = "Anna Jensen"; email = "anna.jensen@example.com"; phone = "30111111"; dateOfBirth = "1998-04-12"; membershipEndDate = (MonthsFromToday 6) },
    @{ role = "MEMBER"; name = "Lucas Nielsen"; email = "lucas.nielsen@example.com"; phone = "30222222"; dateOfBirth = "2001-09-03"; membershipEndDate = (MonthsFromToday 3) },
    @{ role = "MEMBER"; name = "Emma Pedersen"; email = "emma.pedersen@example.com"; phone = "30333333"; dateOfBirth = "1995-01-25"; membershipEndDate = (MonthsFromToday 2) },
    @{ role = "MEMBER"; name = "Oliver Andersen"; email = "oliver.andersen@example.com"; phone = "30444444"; dateOfBirth = "2003-11-17"; membershipEndDate = (MonthsFromToday 4) },
    @{ role = "MEMBER"; name = "Ida Christensen"; email = "ida.christensen@example.com"; phone = "30555555"; dateOfBirth = "1989-07-08"; membershipEndDate = (MonthsFromToday 1) }
)
foreach ($a in $accounts) {
    $found = $existingUsers | Where-Object { $_.email -eq $a.email } | Select-Object -First 1
    if ($found) {
        $userIds[$a.email] = $found.id
        continue
    }
    $body = @{ role = $a.role; name = $a.name; email = $a.email; phone = $a.phone; password = $UserPassword;
        dateOfBirth = $a.dateOfBirth; membershipEndDate = $a.membershipEndDate }
    $userIds[$a.email] = (Invoke-Api POST "/users" $admin $body).id
}

# classes
$mikkel = $userIds["mikkel.hansen@example.com"]
$sofie = $userIds["sofie.larsen@example.com"]
$schedule = @(
    @{ key = "MonSpin"; type = "Spinning"; trainer = $mikkel; date = (Day 0); start = "07:00"; end = "08:00"; capacity = 12 },
    @{ key = "MonYoga"; type = "Yoga"; trainer = $sofie; date = (Day 0); start = "17:30"; end = "18:30"; capacity = 3 },
    @{ key = "TueStrength"; type = "Strength"; trainer = $mikkel; date = (Day 1); start = "07:00"; end = "08:00"; capacity = 10 },
    @{ key = "TueSpin"; type = "Spinning"; trainer = $sofie; date = (Day 1); start = "18:00"; end = "19:00"; capacity = 12 },
    @{ key = "WedYoga"; type = "Yoga"; trainer = $sofie; date = (Day 2); start = "07:00"; end = "08:00"; capacity = 12 },
    @{ key = "WedStrength"; type = "Strength"; trainer = $mikkel; date = (Day 2); start = "17:30"; end = "18:30"; capacity = 10 },
    @{ key = "ThuSpin"; type = "Spinning"; trainer = $mikkel; date = (Day 3); start = "18:00"; end = "19:00"; capacity = 12 },
    @{ key = "FriYoga"; type = "Yoga"; trainer = $sofie; date = (Day 4); start = "07:00"; end = "08:00"; capacity = 12 },
    @{ key = "FriStrength"; type = "Strength"; trainer = $mikkel; date = (Day 4); start = "17:00"; end = "18:00"; capacity = 8 },
    @{ key = "SatYoga"; type = "Yoga"; trainer = $sofie; date = (Day 5); start = "10:00"; end = "11:00"; capacity = 15 },
    @{ key = "SunSpin"; type = "Spinning"; trainer = $mikkel; date = (Day 6); start = "10:00"; end = "11:00"; capacity = 12 }
)
$classIds = @{}
$existingClasses = @(Invoke-Api GET "/classes?from=$(Day 0)&to=$(Day 6)" $admin)
foreach ($c in $schedule) {
    $found = $existingClasses | Where-Object {
        $_.date -eq $c.date -and $_.startTime.Substring(0, 5) -eq $c.start -and $_.status -ne "CANCELLED" } |
        Select-Object -First 1
    if ($found) {
        $classIds[$c.key] = $found.id
        continue
    }
    $body = @{ classTypeId = $typeIds[$c.type]; trainerId = $c.trainer; date = $c.date; startTime = $c.start;
        endTime = $c.end; capacity = $c.capacity }
    $classIds[$c.key] = (Invoke-Api POST "/classes" $admin $body).id
}

# bookings: MonYoga has 3 places, Anna, Lucas and Emma fill it and Oliver and Ida wait.
# A member can book 2 classes a week and can only join a waiting list while under that limit.
$bookings = @(
    @("anna.jensen@example.com", @("MonYoga", "WedStrength"), @()),
    @("lucas.nielsen@example.com", @("MonYoga", "TueSpin"), @()),
    @("emma.pedersen@example.com", @("MonYoga", "FriYoga"), @()),
    @("oliver.andersen@example.com", @("TueStrength"), @("MonYoga")),
    @("ida.christensen@example.com", @("WedYoga"), @("MonYoga"))
)
$memberTokens = @{}
foreach ($b in $bookings) {
    $token = Login $b[0] $UserPassword
    $memberTokens[$b[0]] = $token
    $booked = @(Invoke-Api GET "/bookings/me" $token | ForEach-Object { $_.classId })
    $waiting = @(Invoke-Api GET "/waiting-list/me" $token | ForEach-Object { $_.classId })
    foreach ($key in $b[1]) {
        if ($booked -notcontains $classIds[$key]) {
            $null = Invoke-Api POST "/bookings" $token @{ classId = $classIds[$key] }
        }
    }
    foreach ($key in $b[2]) {
        if ($waiting -notcontains $classIds[$key]) {
            $null = Invoke-Api POST "/waiting-list" $token @{ classId = $classIds[$key] }
        }
    }
}

# workout plans: Anna gets a finished plan, Lucas's request waits for a trainer
$anna = $memberTokens["anna.jensen@example.com"]
$annaPlan = Invoke-Api GET "/workout-plans/me" $anna
if (-not $annaPlan.plan -and -not $annaPlan.hasWaitingRequest) {
    $request = Invoke-Api POST "/plan-requests" $anna @{ goal = "Build strength"; experienceLevel = "Beginner";
        daysPerWeek = 3; limitations = ""; notes = "I have only trained at home before." }
    # the request goes to the trainer with the fewest unfinished requests; that trainer finishes it
    $trainerEmail = if ($request.trainerId -eq $mikkel) { "mikkel.hansen@example.com" } else { "sofie.larsen@example.com" }
    $trainer = Login $trainerEmail $UserPassword
    $plan = @{
        title = "Strength basics"; goal = "Build strength"
        notes = "Warm up for 10 minutes first. Add 2.5 kg when all sets feel easy."
        exercises = @(
            @{ name = "Squat"; sets = 3; repetitions = 8; weight = 40; restPeriod = 90; notes = "" },
            @{ name = "Bench press"; sets = 3; repetitions = 8; weight = 30; restPeriod = 90; notes = "" },
            @{ name = "Bent-over row"; sets = 3; repetitions = 10; weight = 25; restPeriod = 60; notes = "Keep your back straight." },
            @{ name = "Plank"; sets = 3; repetitions = 1; weight = $null; restPeriod = 60; notes = "Hold for 45 seconds." }
        )
    }
    $null = Invoke-Api POST "/plan-requests/$($request.id)/plan" $trainer $plan
}

$lucas = $memberTokens["lucas.nielsen@example.com"]
$lucasPlan = Invoke-Api GET "/workout-plans/me" $lucas
if (-not $lucasPlan.plan -and -not $lucasPlan.hasWaitingRequest) {
    $null = Invoke-Api POST "/plan-requests" $lucas @{ goal = "Lose weight"; experienceLevel = "Intermediate";
        daysPerWeek = 4; limitations = "Sore left knee"; notes = "" }
}

Write-Host "Demo data is ready."
