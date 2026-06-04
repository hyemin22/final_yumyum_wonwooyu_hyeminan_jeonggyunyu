# 식약처 식품영양성분DB → food 테이블 INSERT SQL 생성
# 사용법:
#   .\import_food.ps1
# 출력: food_insert.sql (프로젝트 db 폴더에 생성)
#
# CSV 저장 방법: Excel → 파일 → 다른 이름으로 저장 → CSV UTF-8(BOM 포함)(*.csv)

param(
    [string]$NormalCsv   = "C:\Users\테스트계정\Downloads\20251229_음식DB 19495건.csv",
    [string]$ProcessedCsv = "C:\Users\테스트계정\Downloads\20260429_가공식품_277074건.csv",
    [string]$OutputSql    = "$PSScriptRoot\food_insert.sql",
    [int]   $BatchSize    = 500
)

function Escape-Sql($val) {
    if ($null -eq $val -or $val -eq '') { return 'NULL' }
    $s = $val.ToString().Trim()
    if ($s -eq '') { return 'NULL' }
    $s = $s.Replace("'", "''")
    return "'$s'"
}

function ToFloat($val) {
    if ($null -eq $val -or $val.ToString().Trim() -eq '') { return 'NULL' }
    $d = 0.0
    if ([double]::TryParse($val.ToString(), [System.Globalization.NumberStyles]::Any,
            [System.Globalization.CultureInfo]::InvariantCulture, [ref]$d)) {
        return $d.ToString([System.Globalization.CultureInfo]::InvariantCulture)
    }
    return 'NULL'
}

function ToInt($val) {
    if ($null -eq $val -or $val.ToString().Trim() -eq '') { return 'NULL' }
    $i = 0
    if ([int]::TryParse($val.ToString().Split('.')[0], [ref]$i)) { return $i }
    return 'NULL'
}

function Process-File($csvPath, $source) {
    Write-Host "읽는 중: $csvPath"
    # BOM 제거 후 읽기
    $rows = Import-Csv -Path $csvPath -Encoding UTF8
    Write-Host "  → $($rows.Count)건 로드됨"

    $values = [System.Collections.Generic.List[string]]::new()
    $total  = 0

    foreach ($row in $rows) {
        $foodCode    = Escape-Sql $row.'식품코드'
        $name        = Escape-Sql $row.'식품명'
        $maker       = Escape-Sql $row.'업체명'
        $category    = Escape-Sql $row.'식품대분류명'
        $kcal        = ToInt      $row.'에너지(kcal)'
        $carb        = ToFloat    $row.'탄수화물(g)'
        $protein     = ToFloat    $row.'단백질(g)'
        $fat         = ToFloat    $row.'지방(g)'

        $values.Add("($foodCode, $name, $maker, $category, $kcal, $carb, $protein, $fat, '$source')")
        $total++

        if ($values.Count -ge $BatchSize) {
            $script:writer.WriteLine("INSERT INTO food (food_code, name, maker, category, kcal, carb_g, protein_g, fat_g, source) VALUES")
            $script:writer.WriteLine($values -join ",`n")
            $script:writer.WriteLine("ON DUPLICATE KEY UPDATE")
            $script:writer.WriteLine("  name=VALUES(name), maker=VALUES(maker), kcal=VALUES(kcal),")
            $script:writer.WriteLine("  carb_g=VALUES(carb_g), protein_g=VALUES(protein_g), fat_g=VALUES(fat_g);")
            $script:writer.WriteLine()
            $values.Clear()
            Write-Host "  $total건 처리됨..." -NoNewline
            Write-Host "`r" -NoNewline
        }
    }

    # 나머지
    if ($values.Count -gt 0) {
        $script:writer.WriteLine("INSERT INTO food (food_code, name, maker, category, kcal, carb_g, protein_g, fat_g, source) VALUES")
        $script:writer.WriteLine($values -join ",`n")
        $script:writer.WriteLine("ON DUPLICATE KEY UPDATE")
        $script:writer.WriteLine("  name=VALUES(name), maker=VALUES(maker), kcal=VALUES(kcal),")
        $script:writer.WriteLine("  carb_g=VALUES(carb_g), protein_g=VALUES(protein_g), fat_g=VALUES(fat_g);")
        $script:writer.WriteLine()
    }

    Write-Host "  완료: $total건"
}

# 출력 파일 열기
$script:writer = [System.IO.StreamWriter]::new($OutputSql, $false, [System.Text.Encoding]::UTF8)
$script:writer.WriteLine("-- 식약처 식품영양성분DB 적재")
$script:writer.WriteLine("-- 생성일: $(Get-Date -Format 'yyyy-MM-dd HH:mm')")
$script:writer.WriteLine("USE nyamnyam;")
$script:writer.WriteLine("SET NAMES utf8mb4;")
$script:writer.WriteLine("SET foreign_key_checks = 0;")
$script:writer.WriteLine()

if (Test-Path $NormalCsv) {
    Process-File $NormalCsv 'normal'
} else {
    Write-Warning "음식DB CSV 없음: $NormalCsv"
}

if (Test-Path $ProcessedCsv) {
    Process-File $ProcessedCsv 'processed'
} else {
    Write-Warning "가공식품 CSV 없음: $ProcessedCsv"
}

$script:writer.WriteLine("SET foreign_key_checks = 1;")
$script:writer.Close()

Write-Host "완료 → $OutputSql"
